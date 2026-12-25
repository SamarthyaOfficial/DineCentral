package com.dinecentral.delivery;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.ConflictException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.order.Order;
import com.dinecentral.order.OrderChangedEvent;
import com.dinecentral.order.OrderRepository;
import com.dinecentral.order.OrderStatus;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Our own riders. A rider sees open deliveries of THEIR branch, takes one, marks it picked up and then
 * delivered. The customer's phone number is shown only to the rider who took the order.
 * Two riders tapping "Accept" at once cannot both win: the order's version number makes one of them fail.
 */
@Service
public class RiderService {

    private static final Set<OrderStatus> WAITING = EnumSet.of(OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.READY);
    private static final Set<OrderStatus> ACTIVE = EnumSet.of(OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY);

    public record Item(String name, int quantity) {
    }

    public record Delivery(Long id, String status, String address, String phone, BigDecimal total, String branchName,
                           boolean mine, List<Item> items) {
    }

    public record Board(List<Delivery> open, List<Delivery> mine) {
    }

    private final OrderRepository orders;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public RiderService(OrderRepository orders, UserRepository users, ApplicationEventPublisher events, Clock clock) {
        this.orders = orders;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Board board(AuthUser me) {
        Long branch = rider(me).getBranchId();
        Instant since = Instant.now(clock).minus(Duration.ofHours(24));
        return new Board(
                orders.findOpenDeliveries(branch, WAITING, since).stream().map(o -> toDto(o, false)).toList(),
                orders.findByRider(me.id(), ACTIVE).stream().map(o -> toDto(o, true)).toList());
    }

    @Transactional
    public void accept(AuthUser me, Long orderId) {
        User rider = rider(me);
        Order order = find(orderId);
        if (!order.getBranch().getId().equals(rider.getBranchId()) || !order.isDelivery() || !"OWN".equals(order.getDeliveryProvider())) {
            throw notFound(orderId);
        }
        if (order.getRider() != null) {
            if (order.getRider().getId().equals(me.id())) {
                return; // tapping twice is harmless
            }
            throw new ConflictException("Another rider has already taken this order");
        }
        if (!WAITING.contains(order.getStatus())) {
            throw new BusinessRuleException("This order is no longer waiting for a rider");
        }
        order.assignRider(rider);
        announce(order);
    }

    @Transactional
    public void pickedUp(AuthUser me, Long orderId) {
        Order order = mine(me, orderId);
        if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
            return;
        }
        if (order.getStatus() != OrderStatus.READY) {
            throw new BusinessRuleException("The kitchen has not finished this order yet");
        }
        order.markOutForDelivery(Instant.now(clock));
        announce(order);
    }

    @Transactional
    public void delivered(AuthUser me, Long orderId) {
        Order order = mine(me, orderId);
        if (order.getStatus() == OrderStatus.COMPLETED) {
            return;
        }
        if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY) {
            throw new BusinessRuleException("Pick the order up first");
        }
        order.markDelivered(Instant.now(clock));
        announce(order);
    }

    private User rider(AuthUser me) {
        return users.findById(me.id()).filter(User::isActive).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Order find(Long orderId) {
        return orders.findWithDetailsById(orderId).orElseThrow(() -> notFound(orderId));
    }

    private Order mine(AuthUser me, Long orderId) {
        rider(me);
        Order order = find(orderId);
        if (order.getRider() == null || !order.getRider().getId().equals(me.id())) {
            throw notFound(orderId);
        }
        return order;
    }

    private void announce(Order o) {
        events.publishEvent(new OrderChangedEvent(o.getId(), o.getBranch().getId(), o.getUser().getId(), o.getStatus()));
    }

    private static NotFoundException notFound(Long orderId) {
        return new NotFoundException("Order " + orderId + " not found");
    }

    private static Delivery toDto(Order o, boolean mine) {
        return new Delivery(o.getId(), o.getStatus().name(), o.getDeliveryAddress(), mine ? o.getDeliveryPhone() : null, o.getTotal(),
                o.getBranch().getName(), mine, o.getItems().stream().map(i -> new Item(i.getItemName(), i.getQuantity())).toList());
    }
}
