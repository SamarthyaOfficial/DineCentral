package com.dinecentral.order;

import com.dinecentral.branch.Branch;
import com.dinecentral.branch.BranchRepository;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.menu.MenuItem;
import com.dinecentral.menu.MenuItemRepository;
import com.dinecentral.payment.PaymentGateway;
import com.dinecentral.payment.PaymentGateway.CheckoutRequest;
import com.dinecentral.payment.PaymentGateway.CheckoutSession;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * All order business rules. Two principles run through this class:
 *  1. NEVER TRUST THE CLIENT: prices and totals come from our database, not the request.
 *  2. OWNERSHIP: every lookup is scoped to the logged-in user's id.
 */
@Service
public class OrderService {

    static final int MAX_QUANTITY_PER_ITEM = 20;

    private final OrderRepository orders;
    private final MenuItemRepository menuItems;
    private final BranchRepository branches;
    private final UserRepository users;
    private final PaymentGateway payments;
    private final com.dinecentral.delivery.DeliverySettings delivery;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;
    private final String frontendUrl;

    public OrderService(OrderRepository orders, MenuItemRepository menuItems, BranchRepository branches,
                        UserRepository users, PaymentGateway payments, com.dinecentral.delivery.DeliverySettings delivery, Clock clock,
                        TransactionTemplate tx, ApplicationEventPublisher events, @Value("${app.frontend-url}") String frontendUrl) {
        this.orders = orders;
        this.menuItems = menuItems;
        this.branches = branches;
        this.users = users;
        this.payments = payments;
        this.delivery = delivery;
        this.clock = clock;
        this.tx = tx;
        this.events = events;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    /**
     * @Transactional: the order row and ALL its lines are saved together or not at all.
     * If any line fails validation midway, nothing is written.
     */
    @Transactional
    public OrderDto create(Long userId, CreateOrderRequest req) {
        Branch branch = branches.findById(req.branchId())
                .orElseThrow(() -> new NotFoundException("Branch " + req.branchId() + " not found"));

        // Merge duplicates (the same item sent twice) so the per-item cap can't be dodged.
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (CreateOrderRequest.Line line : req.items()) {
            quantities.merge(line.menuItemId(), line.quantity(), Integer::sum);
        }

        // One query for all items; PRICES COME FROM HERE, not from the request.
        Map<Long, MenuItem> found = menuItems.findAllById(quantities.keySet()).stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));

        User userRef = users.getReferenceById(userId); // a lightweight reference, no extra SELECT
        Order order = new Order(userRef, branch, Instant.now(clock));

        quantities.forEach((itemId, qty) -> {
            MenuItem item = found.get(itemId);
            if (item == null || !item.isAvailable()) {
                throw new BusinessRuleException("Menu item " + itemId + " is not available");
            }
            if (qty > MAX_QUANTITY_PER_ITEM) {
                throw new BusinessRuleException("At most " + MAX_QUANTITY_PER_ITEM + " of each item per order");
            }
            order.addLine(item.getId(), item.getName(), item.getPrice(), qty);
        });

        if (req.delivery() != null) {
            order.deliverTo(req.delivery().address().strip(), req.delivery().phone().strip(), delivery.fee(), delivery.provider());
        }

        return OrderDto.from(orders.save(order));
    }

    /**
     * Starts payment. The external call happens inside a DB transaction here, which holds a
     * connection for the call's duration: acceptable at this scale; a busier system would
     * split it (see INTERVIEW_NOTES).
     */
    @Transactional
    public CheckoutResponse startCheckout(Long userId, Long orderId) {
        Order order = ownedOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessRuleException("Only unpaid orders can be checked out");
        }

        List<CheckoutRequest.Line> lines = order.getItems().stream()
                .map(i -> new CheckoutRequest.Line(i.getItemName(), toCents(i.getUnitPrice()), i.getQuantity()))
                .collect(Collectors.toCollection(java.util.ArrayList::new));
        if (order.getDeliveryFee().signum() > 0) {
            lines.add(new CheckoutRequest.Line("Delivery fee", toCents(order.getDeliveryFee()), 1));
        }
        String success = frontendUrl + "/checkout/success?order=" + orderId + "&session_id={CHECKOUT_SESSION_ID}";
        String cancel = frontendUrl + "/checkout/cancelled?order=" + orderId;

        CheckoutSession session = payments.createCheckout(new CheckoutRequest(orderId, lines, success, cancel));
        order.attachPaymentReference(session.reference());
        return new CheckoutResponse(session.url(), payments.provider());
    }

    /**
     * Called when the browser comes back from the payment page. We do NOT believe the browser:
     * we ask the provider. IDEMPOTENT: confirming an already-paid order just returns it, even
     * if two confirm requests arrive at the same moment (double click, retry, React StrictMode).
     *
     * Not @Transactional itself: the transaction is opened by hand with TransactionTemplate so
     * we can catch the optimistic-lock failure, which is only thrown at COMMIT time, i.e. after
     * a method-level @Transactional would already have exited and could no longer catch it.
     */
    public OrderDto confirmPayment(Long userId, Long orderId, String reference) {
        try {
            return tx.execute(status -> doConfirmPayment(userId, orderId, reference));
        } catch (OptimisticLockingFailureException concurrent) {
            // Another request changed this order between our read and our write (@Version).
            // If that request already paid it, our goal is met: report the current state.
            OrderDto current = getMine(userId, orderId);
            if (OrderStatus.valueOf(current.status()).isPaidOrBeyond()) {
                return current;
            }
            throw concurrent; // something else changed it: let the client retry (HTTP 409)
        }
    }

    private OrderDto doConfirmPayment(Long userId, Long orderId, String reference) {
        Order order = ownedOrder(userId, orderId);
        if (order.getStatus().isPaidOrBeyond()) {
            return OrderDto.from(order); // already confirmed (refresh, double click, retry)
        }
        // The reference must be the one WE created for THIS order: stops someone replaying
        // a different, genuinely-paid session against a different order.
        if (!reference.equals(order.getPaymentReference())) {
            throw new BusinessRuleException("Payment reference does not match this order");
        }
        if (!payments.isPaid(reference)) {
            throw new BusinessRuleException("Payment has not been completed");
        }
        order.markPaid(Instant.now(clock)); // @Version guards against two simultaneous confirms
        // Tell the live screens (kitchen display, customer tracking). Delivered only AFTER this transaction commits.
        events.publishEvent(new OrderChangedEvent(order.getId(), order.getBranch().getId(), userId, OrderStatus.PAID));
        return OrderDto.from(order);
    }

    /** The customer says "I have my food": their own READY order becomes COMPLETED. Repeating it is harmless. */
    @Transactional
    public OrderDto markCollected(Long userId, Long orderId) {
        Order order = ownedOrder(userId, orderId);
        if (order.getStatus() == OrderStatus.COMPLETED) {
            return OrderDto.from(order);
        }
        // A delivery is received once the rider has it on the road; a pick-up once it is ready at the counter.
        if (order.isDelivery()) {
            if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY) {
                throw new BusinessRuleException("Your order is not out for delivery yet");
            }
            order.markDelivered(Instant.now(clock));
        } else {
            if (order.getStatus() != OrderStatus.READY) {
                throw new BusinessRuleException("Your order is not ready for pick-up yet");
            }
            order.moveTo(OrderStatus.COMPLETED);
        }
        events.publishEvent(new OrderChangedEvent(order.getId(), order.getBranch().getId(), userId, OrderStatus.COMPLETED));
        return OrderDto.from(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listMine(Long userId) {
        return orders.findAllByUserId(userId).stream().map(OrderDto::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getMine(Long userId, Long orderId) {
        return OrderDto.from(ownedOrder(userId, orderId));
    }

    /** Someone else's order looks exactly like a missing one (404), so ids can't be probed. */
    private Order ownedOrder(Long userId, Long orderId) {
        return orders.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " not found"));
    }

    private static long toCents(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
