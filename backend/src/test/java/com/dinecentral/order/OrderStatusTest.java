package com.dinecentral.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The state machine is pure logic, so we can test EVERY possible transition cheaply. */
class OrderStatusTest {

    @Test
    void happyPathIsAllowedStepByStep() {
        assertThat(OrderStatus.PENDING_PAYMENT.canMoveTo(OrderStatus.PAID)).isTrue();
        assertThat(OrderStatus.PAID.canMoveTo(OrderStatus.PREPARING)).isTrue();
        assertThat(OrderStatus.PREPARING.canMoveTo(OrderStatus.READY)).isTrue();
        assertThat(OrderStatus.READY.canMoveTo(OrderStatus.COMPLETED)).isTrue();
    }

    @Test
    void unpaidOrderCanBeCancelledButPaidOneCannotSkipAhead() {
        assertThat(OrderStatus.PENDING_PAYMENT.canMoveTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.PENDING_PAYMENT.canMoveTo(OrderStatus.READY)).isFalse();
        assertThat(OrderStatus.PAID.canMoveTo(OrderStatus.READY)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"COMPLETED", "CANCELLED"})
    void finalStatusesAllowNothing(OrderStatus finalStatus) {
        assertThat(finalStatus.allowedNext()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void noStatusCanMoveBackwardsOrToItself(OrderStatus from) {
        Set<OrderStatus> earlier = EnumSet.range(OrderStatus.PENDING_PAYMENT, from);
        assertThat(from.allowedNext()).doesNotContainAnyElementsOf(earlier);
    }

    @Test
    void paidOrBeyondDetection() {
        assertThat(OrderStatus.PENDING_PAYMENT.isPaidOrBeyond()).isFalse();
        assertThat(OrderStatus.CANCELLED.isPaidOrBeyond()).isFalse();
        assertThat(OrderStatus.PAID.isPaidOrBeyond()).isTrue();
        assertThat(OrderStatus.COMPLETED.isPaidOrBeyond()).isTrue();
    }
}
