package com.dinecentral.live;

import static org.assertj.core.api.Assertions.assertThat;

import com.dinecentral.live.OrderEventBroadcaster.Subscriber;
import com.dinecentral.order.OrderChangedEvent;
import com.dinecentral.order.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The hub's behaviour with fake "browser connections": no network, no Spring. */
class OrderEventBroadcasterTest {

    /** A pretend browser that records what it was sent. */
    static class FakeClient implements Subscriber {
        final List<String> received = new ArrayList<>();
        boolean alive = true;
        boolean closed;

        @Override public boolean send(String eventName, String data) {
            if (!alive) return false;
            received.add(eventName + " " + data);
            return true;
        }
        @Override public boolean heartbeat() { return alive; }
        @Override public void close() { closed = true; }
    }

    private final OrderEventBroadcaster hub = new OrderEventBroadcaster();

    @Test
    void messagesReachOnlySubscribersOfThatTopic() {
        FakeClient branch1 = new FakeClient(), branch2 = new FakeClient();
        hub.subscribe(OrderEventBroadcaster.branchTopic(1L), branch1);
        hub.subscribe(OrderEventBroadcaster.branchTopic(2L), branch2);

        hub.publish(OrderEventBroadcaster.branchTopic(1L), "order-changed", "{}");

        assertThat(branch1.received).hasSize(1);
        assertThat(branch2.received).isEmpty();
    }

    @Test
    void anOrderChangeIsAnnouncedToTheBranchAndToThatOrderOnly() {
        FakeClient kitchen = new FakeClient(), customer42 = new FakeClient(), customer43 = new FakeClient();
        hub.subscribe(OrderEventBroadcaster.branchTopic(1L), kitchen);
        hub.subscribe(OrderEventBroadcaster.orderTopic(42L), customer42);
        hub.subscribe(OrderEventBroadcaster.orderTopic(43L), customer43);

        hub.onOrderChanged(new OrderChangedEvent(42L, 1L, 7L, OrderStatus.READY));

        assertThat(kitchen.received).containsExactly("order-changed {\"orderId\":42,\"status\":\"READY\"}");
        assertThat(customer42.received).hasSize(1);
        assertThat(customer43.received).isEmpty();
    }

    @Test
    void theMessageNeverContainsOrderDetails() {
        FakeClient c = new FakeClient();
        hub.subscribe(OrderEventBroadcaster.orderTopic(5L), c);
        hub.onOrderChanged(new OrderChangedEvent(5L, 1L, 99L, OrderStatus.PAID));
        assertThat(c.received.get(0)).doesNotContain("99").doesNotContain("userId").doesNotContain("items");
    }

    @Test
    void deadConnectionsAreDroppedWhenTheyFailToReceive() {
        FakeClient dead = new FakeClient(), alive = new FakeClient();
        hub.subscribe("t", dead);
        hub.subscribe("t", alive);
        dead.alive = false;

        hub.publish("t", "e", "{}");

        assertThat(hub.subscriberCount()).isEqualTo(1);
    }

    @Test
    void theHeartbeatDropsDeadConnectionsAndKeepsLiveOnes() {
        FakeClient dead = new FakeClient(), alive = new FakeClient();
        hub.subscribe("t", dead);
        hub.subscribe("u", alive);
        dead.alive = false;

        hub.heartbeat();

        assertThat(hub.subscriberCount()).isEqualTo(1);
    }

    @Test
    void unsubscribingStopsDelivery() {
        FakeClient c = new FakeClient();
        Runnable unsubscribe = hub.subscribe("t", c);
        unsubscribe.run();
        hub.publish("t", "e", "{}");
        assertThat(c.received).isEmpty();
        assertThat(hub.subscriberCount()).isZero();
    }

    @Test
    void refusesNewConnectionsAtCapacityInsteadOfExhaustingMemory() {
        for (int i = 0; i < OrderEventBroadcaster.MAX_SUBSCRIBERS; i++) {
            assertThat(hub.subscribe("t" + (i % 10), new FakeClient())).isNotNull();
        }
        assertThat(hub.subscribe("t", new FakeClient())).isNull();
    }
}
