package com.dinecentral.order;

/**
 * "Something about this order changed." Published inside the database transaction; the live
 * broadcaster only reacts to it AFTER the transaction commits, so screens never hear about a change
 * that then gets rolled back.
 */
public record OrderChangedEvent(Long orderId, Long branchId, Long userId, OrderStatus status) {
}
