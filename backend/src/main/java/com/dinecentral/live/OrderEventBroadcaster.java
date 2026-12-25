package com.dinecentral.live;

import com.dinecentral.order.OrderChangedEvent;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * The hub that pushes live updates to open screens (Server-Sent Events).
 *
 * Picture a radio station: screens "tune in" to a TOPIC ("branch:1" = everything in branch 1's
 * kitchen, "order:42" = just order 42). When an order changes, we broadcast on the matching topics.
 *
 * We send only a tiny "something changed" message, never order details. Screens then re-ask the
 * normal, access-checked API for fresh data. That keeps secrets out of the stream and means a
 * missed message can never leave a screen with wrong data (it just refetches on reconnect).
 *
 * LIMIT: subscribers live in this server's memory, so it works for ONE backend instance. With several
 * instances you would put a message bus in between (Redis pub/sub or Postgres LISTEN/NOTIFY).
 */
@Component
public class OrderEventBroadcaster {

    /** Anything that can receive events: a browser connection in production, a fake in tests. */
    public interface Subscriber {
        /** @return false if the connection is dead and should be dropped */
        boolean send(String eventName, String data);

        boolean heartbeat();

        void close();
    }

    private static final Logger log = LoggerFactory.getLogger(OrderEventBroadcaster.class);
    static final int MAX_SUBSCRIBERS = 2000;

    private final Map<String, Set<Subscriber>> topics = new ConcurrentHashMap<>();

    public static String branchTopic(Long branchId) {
        return "branch:" + branchId;
    }

    public static String orderTopic(Long orderId) {
        return "order:" + orderId;
    }

    /** @return a handle to call when the connection ends, or null if the server is at capacity */
    public Runnable subscribe(String topic, Subscriber subscriber) {
        if (subscriberCount() >= MAX_SUBSCRIBERS) {
            log.warn("Live connection refused: {} subscribers already", MAX_SUBSCRIBERS);
            return null;
        }
        topics.computeIfAbsent(topic, t -> ConcurrentHashMap.newKeySet()).add(subscriber);
        return () -> unsubscribe(topic, subscriber);
    }

    private void unsubscribe(String topic, Subscriber subscriber) {
        Set<Subscriber> set = topics.get(topic);
        if (set != null) {
            set.remove(subscriber);
            if (set.isEmpty()) {
                topics.remove(topic, set);
            }
        }
    }

    public void publish(String topic, String eventName, String data) {
        Set<Subscriber> set = topics.get(topic);
        if (set == null) {
            return;
        }
        for (Subscriber s : set) {
            if (!s.send(eventName, data)) {
                unsubscribe(topic, s); // dead connection: forget it
            }
        }
    }

    /** AFTER_COMMIT: only announce changes that really were saved. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderChanged(OrderChangedEvent e) {
        String data = "{\"orderId\":" + e.orderId() + ",\"status\":\"" + e.status().name() + "\"}";
        publish(branchTopic(e.branchId()), "order-changed", data);
        publish(orderTopic(e.orderId()), "order-changed", data);
    }

    /** Proxies and browsers close silent connections; a comment line every 25 s keeps them open. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        topics.forEach((topic, set) -> set.removeIf(s -> !s.heartbeat()));
        topics.values().removeIf(Set::isEmpty);
    }

    /** Is any screen currently following this topic? Used to show "online" in the order chat. */
    public boolean hasSubscribers(String topic) {
        Set<Subscriber> set = topics.get(topic);
        return set != null && !set.isEmpty();
    }

    public int subscriberCount() {
        return topics.values().stream().mapToInt(Set::size).sum();
    }
}
