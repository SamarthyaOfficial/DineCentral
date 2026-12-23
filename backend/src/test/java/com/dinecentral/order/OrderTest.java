package com.dinecentral.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dinecentral.common.BusinessRuleException;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Unit tests of the Order entity's own rules: no Spring, no database. */
class OrderTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    private Order newOrder() {
        return new Order(null, null, NOW);
    }

    @Test
    void totalIsExactSumOfLineTotals() {
        Order o = newOrder();
        o.addLine(1L, "Pizza", new BigDecimal("10.50"), 2);   // 21.00
        o.addLine(2L, "Cola", new BigDecimal("2.50"), 3);     //  7.50
        assertThat(o.getTotal()).isEqualByComparingTo("28.50");
    }

    @Test
    void decimalMoneyHasNoFloatingPointDrift() {
        Order o = newOrder();
        o.addLine(1L, "A", new BigDecimal("0.10"), 3);
        o.addLine(2L, "B", new BigDecimal("0.20"), 1);
        assertThat(o.getTotal()).isEqualByComparingTo("0.50");
    }

    @Test
    void newOrderStartsUnpaid() {
        assertThat(newOrder().getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
    }

    @Test
    void markPaidMovesStatusAndRecordsTime() {
        Order o = newOrder();
        o.markPaid(NOW);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(o.getPaidAt()).isEqualTo(NOW);
    }

    @Test
    void illegalTransitionIsRejected() {
        Order o = newOrder();
        assertThatThrownBy(() -> o.moveTo(OrderStatus.READY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING_PAYMENT")
                .hasMessageContaining("READY");
    }

    @Test
    void payingTwiceIsRejectedByTheStateMachine() {
        Order o = newOrder();
        o.markPaid(NOW);
        assertThatThrownBy(() -> o.markPaid(NOW)).isInstanceOf(BusinessRuleException.class);
    }
}
