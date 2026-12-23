package com.dinecentral.order;

import java.util.EnumSet;
import java.util.Set;

/**
 * The life of an order as a small STATE MACHINE. Each status lists the only statuses it may
 * move to next, so illegal jumps (READY -> PENDING_PAYMENT) are impossible by construction
 * and the rule lives in ONE place, easy to unit test.
 */
public enum OrderStatus {
    PENDING_PAYMENT, PAID, PREPARING, READY, COMPLETED, CANCELLED;

    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING_PAYMENT -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(PREPARING);
            case PREPARING -> EnumSet.of(READY);
            case READY -> EnumSet.of(COMPLETED);
            case COMPLETED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canMoveTo(OrderStatus next) {
        return allowedNext().contains(next);
    }

    /** True once payment has been confirmed (used to make "confirm" idempotent). */
    public boolean isPaidOrBeyond() {
        return this != PENDING_PAYMENT && this != CANCELLED;
    }
}
