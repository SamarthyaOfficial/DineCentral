package com.dinecentral.fulfilment;

import static org.assertj.core.api.Assertions.assertThat;

import com.dinecentral.order.OrderStatus;
import com.dinecentral.user.Role;
import org.junit.jupiter.api.Test;

/** Who may move an order to which stage (a pure rule table, so we can test every combination). */
class FulfilmentRulesTest {

    @Test
    void cooksPrepareMarkReadyAndMayConfirmCollection() {
        assertThat(FulfilmentRules.mayMove(Role.KITCHEN, OrderStatus.PREPARING)).isTrue();
        assertThat(FulfilmentRules.mayMove(Role.KITCHEN, OrderStatus.READY)).isTrue();
        assertThat(FulfilmentRules.mayMove(Role.KITCHEN, OrderStatus.COMPLETED)).isTrue();
    }

    @Test
    void counterStaffOnlyHandOver() {
        assertThat(FulfilmentRules.mayMove(Role.STAFF, OrderStatus.COMPLETED)).isTrue();
        assertThat(FulfilmentRules.mayMove(Role.STAFF, OrderStatus.PREPARING)).isFalse();
        assertThat(FulfilmentRules.mayMove(Role.STAFF, OrderStatus.READY)).isFalse();
    }

    @Test
    void managersMayDoAllThreeAndCustomersNone() {
        for (OrderStatus s : new OrderStatus[]{OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COMPLETED}) {
            assertThat(FulfilmentRules.mayMove(Role.MANAGER, s)).isTrue();
            assertThat(FulfilmentRules.mayMove(Role.CUSTOMER, s)).isFalse();
        }
    }

    @Test
    void nobodyMayForcePaymentStatusesFromTheKitchenScreens() {
        for (Role r : Role.values()) {
            assertThat(FulfilmentRules.mayMove(r, OrderStatus.PAID)).isFalse();
            assertThat(FulfilmentRules.mayMove(r, OrderStatus.PENDING_PAYMENT)).isFalse();
            assertThat(FulfilmentRules.mayMove(r, OrderStatus.CANCELLED)).isFalse();
        }
    }
}
