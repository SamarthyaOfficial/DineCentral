package com.dinecentral.delivery;

import com.dinecentral.order.Order;
import com.dinecentral.order.OrderChangedEvent;
import com.dinecentral.order.OrderRepository;
import com.dinecentral.order.OrderStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hands DOORDASH orders to DoorDash once the food is ready, then asks every few seconds how they are doing.
 * (DoorDash can also call us back with "webhooks", but that needs a public web address; polling works anywhere.)
 * The network calls happen OUTSIDE database transactions. If DoorDash refuses, our own riders take over.
 */
@Component
public class DoorDashDispatcher {

    private static final Set<OrderStatus> TRACKED = EnumSet.of(OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY);
    private static final Set<String> ON_THE_ROAD = Set.of("picked_up", "enroute_to_dropoff", "arrived_at_dropoff");

    private record Job(Long orderId, String externalId, String pickupAddress, String pickupName, String pickupPhone,
                       String address, String phone, long cents) {
    }

    private final OrderRepository orders;
    private final DoorDashClient doorDash;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final String pickupAddressOverride;

    public DoorDashDispatcher(OrderRepository orders, DoorDashClient doorDash, TransactionTemplate tx, ApplicationEventPublisher events,
                              Clock clock, @Value("${app.delivery.doordash.pickup-address:}") String pickupAddressOverride) {
        this.orders = orders;
        this.doorDash = doorDash;
        this.tx = tx;
        this.events = events;
        this.clock = clock;
        this.pickupAddressOverride = pickupAddressOverride.trim();
    }

    @Scheduled(fixedDelay = 15_000)
    public void sync() {
        if (!doorDash.configured()) {
            return;
        }
        List<Job> jobs = tx.execute(s -> orders.findExternalDeliveries(TRACKED, Instant.now(clock).minus(Duration.ofHours(24))).stream()
                .map(o -> new Job(o.getId(), o.getDeliveryExternalId(),
                        pickupAddressOverride.isEmpty() ? o.getBranch().getAddress() : pickupAddressOverride,
                        o.getBranch().getName(), o.getBranch().getPhone(), o.getDeliveryAddress(), o.getDeliveryPhone(),
                        o.getTotal().movePointRight(2).longValue()))
                .toList());
        jobs.forEach(this::handle);
    }

    private void handle(Job job) {
        if (job.externalId() == null) {
            String id = "dinecentral-" + job.orderId() + "-" + UUID.randomUUID().toString().substring(0, 8);
            var created = doorDash.create(id, job.pickupAddress(), job.pickupName(), job.pickupPhone(), job.address(), job.phone(), job.cents());
            update(job.orderId(), order -> {
                if (created.isPresent()) {
                    order.externalDeliveryCreated(id, created.get().status(), created.get().trackingUrl());
                } else {
                    order.useOwnRiders();
                }
            });
        } else {
            doorDash.get(job.externalId()).ifPresent(d -> update(job.orderId(), order -> apply(order, d.status())));
        }
    }

    private void apply(Order order, String status) {
        order.externalDeliveryStatus(status);
        Instant now = Instant.now(clock);
        if ("cancelled".equals(status) && order.getStatus() == OrderStatus.READY) {
            order.useOwnRiders();
        } else if (ON_THE_ROAD.contains(status) && order.getStatus() == OrderStatus.READY) {
            order.markOutForDelivery(now);
        } else if ("delivered".equals(status)) {
            if (order.getStatus() == OrderStatus.READY) {
                order.markOutForDelivery(now); // we missed the in-between update
            }
            if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                order.markDelivered(now);
            }
        }
    }

    private void update(Long orderId, java.util.function.Consumer<Order> change) {
        tx.executeWithoutResult(s -> orders.findWithDetailsById(orderId).ifPresent(o -> {
            String before = o.getStatus() + "/" + o.getDeliveryExternalId() + "/" + o.getDeliveryProvider();
            change.accept(o);
            if (!before.equals(o.getStatus() + "/" + o.getDeliveryExternalId() + "/" + o.getDeliveryProvider())) {
                events.publishEvent(new OrderChangedEvent(o.getId(), o.getBranch().getId(), o.getUser().getId(), o.getStatus()));
            }
        }));
    }
}
