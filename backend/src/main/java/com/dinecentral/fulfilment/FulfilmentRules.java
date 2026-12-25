package com.dinecentral.fulfilment;

import com.dinecentral.order.OrderStatus;
import com.dinecentral.user.Role;
import java.util.EnumSet;
import java.util.Set;

/**
 * Who may move an order to which stage. This is separate from the order's own state machine
 * (OrderStatus): that says which jumps are POSSIBLE; this says which ROLE is ALLOWED to make them.
 *
 *   KITCHEN  : PAID -> PREPARING -> READY -> COMPLETED   (cooks; small kitchens hand over themselves)
 *   STAFF    : READY -> COMPLETED           (counter hands the food over)
 *   MANAGER  : any of those stages
 *   CUSTOMER : none here (they may only confirm they collected their OWN ready order, see OrderService)
 */
public final class FulfilmentRules {

    private FulfilmentRules() {
    }

    public static Set<OrderStatus> allowedTargets(Role role) {
        return switch (role) {
            case KITCHEN -> EnumSet.of(OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COMPLETED);
            case STAFF -> EnumSet.of(OrderStatus.COMPLETED);
            case MANAGER -> EnumSet.of(OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COMPLETED);
            case CUSTOMER, RIDER -> EnumSet.noneOf(OrderStatus.class); // riders use their own delivery actions
        };
    }

    public static boolean mayMove(Role role, OrderStatus target) {
        return allowedTargets(role).contains(target);
    }
}
