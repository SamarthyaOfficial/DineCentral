package com.dinecentral.fulfilment;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.order.Order;
import com.dinecentral.order.OrderChangedEvent;
import com.dinecentral.order.OrderRepository;
import com.dinecentral.order.OrderStatus;
import com.dinecentral.user.Role;
import com.dinecentral.user.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The restaurant side of an order: the kitchen queue and moving orders through the stages. */
@Service
public class FulfilmentService {

    private final OrderRepository orders;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /** The queue only shows orders paid within this window: yesterday's leftovers should not clog today's screen. */
    static final Duration QUEUE_WINDOW = Duration.ofHours(24);

    public FulfilmentService(OrderRepository orders, UserRepository users, ApplicationEventPublisher events, Clock clock) {
        this.orders = orders;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Which branch's orders does this person work with?
     *  - Kitchen / counter staff: always THEIR branch. Asking for another one is refused.
     *  - Managers oversee every branch, so they must say which one they are looking at.
     */
    public Long resolveBranch(AuthUser me, Long requestedBranchId) {
        if (me.role() == Role.MANAGER) {
            if (requestedBranchId == null) {
                throw new BadRequestException("branchId is required for managers");
            }
            return requestedBranchId;
        }
        Long own = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found")).getBranchId();
        if (requestedBranchId != null && !requestedBranchId.equals(own)) {
            throw new AccessDeniedException("You can only see your own branch");
        }
        return own;
    }

    @Transactional(readOnly = true)
    public List<KitchenOrderDto> queue(AuthUser me, Long requestedBranchId, Set<OrderStatus> statuses) {
        Long branchId = resolveBranch(me, requestedBranchId);
        return orders.findByBranchAndStatuses(branchId, statuses, Instant.now(clock).minus(QUEUE_WINDOW)).stream().map(KitchenOrderDto::from).toList();
    }

    /**
     * Moves an order to the next stage. Three layers of protection, in order:
     *  1. branch  : someone else's branch looks like "not found" (404), so ids cannot be probed
     *  2. role    : is this ROLE allowed to make this move at all? (403)
     *  3. stage   : is this jump legal for the order right now? (422, from the order's state machine)
     * Repeating the same move is harmless (idempotent): a double tap does not error.
     */
    @Transactional
    public KitchenOrderDto advance(AuthUser me, Long orderId, OrderStatus target) {
        Order order = orders.findWithDetailsById(orderId).orElseThrow(() -> new NotFoundException("Order " + orderId + " not found"));

        if (me.role() != Role.MANAGER) {
            Long ownBranch = users.findById(me.id()).orElseThrow(() -> new NotFoundException("User not found")).getBranchId();
            if (!order.getBranch().getId().equals(ownBranch)) {
                throw new NotFoundException("Order " + orderId + " not found");
            }
        }
        if (!FulfilmentRules.mayMove(me.role(), target)) {
            throw new AccessDeniedException("Your role may not move an order to " + target);
        }
        if (order.getStatus() == target) {
            return KitchenOrderDto.from(order);
        }
        if (target == OrderStatus.COMPLETED && order.isDelivery() && me.role() != Role.MANAGER) {
            throw new BusinessRuleException("A delivery order is completed by the rider");
        }
        order.moveTo(target); // throws BusinessRuleException (422) for an illegal jump
        events.publishEvent(new OrderChangedEvent(order.getId(), order.getBranch().getId(), order.getUser().getId(), target));
        return KitchenOrderDto.from(order);
    }
}
