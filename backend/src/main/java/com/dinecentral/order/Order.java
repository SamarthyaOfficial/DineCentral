package com.dinecentral.order;

import com.dinecentral.branch.Branch;
import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The aggregate root for an order. Business rules live HERE (status changes, total), not in
 * the controller, so they can't be bypassed and are testable without a database.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "payment_reference")
    private String paymentReference;

    /**
     * OPTIMISTIC LOCKING. Hibernate adds "WHERE version = ?" to every UPDATE and bumps it.
     * If two requests load the same order and both try to save, the second finds the version
     * changed, updates 0 rows, and Hibernate throws instead of silently overwriting.
     * No DB row locks are held while users think, so it scales well when conflicts are rare.
     */
    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "fulfilment_type", nullable = false)
    private String fulfilmentType = "PICKUP";

    @Column(name = "delivery_address")
    private String deliveryAddress;

    @Column(name = "delivery_phone")
    private String deliveryPhone;

    @Column(name = "delivery_fee", nullable = false)
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    @Column(name = "delivery_provider")
    private String deliveryProvider;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rider_id")
    private User rider;

    @Column(name = "delivery_external_id")
    private String deliveryExternalId;

    @Column(name = "delivery_status")
    private String deliveryStatus;

    @Column(name = "delivery_tracking_url")
    private String deliveryTrackingUrl;

    @Column(name = "out_for_delivery_at")
    private Instant outForDeliveryAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    // cascade ALL: saving/deleting an Order saves/deletes its lines too (one aggregate).
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @org.hibernate.annotations.BatchSize(size = 50) // a page of orders loads all its lines in one query
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(User user, Branch branch, Instant now) {
        this.user = user;
        this.branch = branch;
        this.createdAt = now;
        this.status = OrderStatus.PENDING_PAYMENT;
    }

    /** Adds a line with the price captured NOW, and keeps the total in sync. */
    public void addLine(Long menuItemId, String name, BigDecimal unitPrice, int quantity) {
        items.add(new OrderItem(this, menuItemId, name, unitPrice, quantity));
        recalculateTotal();
    }

    /** Food plus the delivery fee (if any). */
    private void recalculateTotal() {
        total = items.stream().map(OrderItem::lineTotal).reduce(deliveryFee, BigDecimal::add);
    }

    /** Turns this order into a home delivery. */
    public void deliverTo(String address, String phone, BigDecimal fee, String provider) {
        this.fulfilmentType = "DELIVERY";
        this.deliveryAddress = address;
        this.deliveryPhone = phone;
        this.deliveryFee = fee;
        this.deliveryProvider = provider;
        recalculateTotal();
    }

    public boolean isDelivery() {
        return "DELIVERY".equals(fulfilmentType);
    }

    /** The ONLY way to change status; illegal jumps throw. */
    public void moveTo(OrderStatus next) {
        boolean wrongRoute = (next == OrderStatus.OUT_FOR_DELIVERY && !isDelivery())
                || (next == OrderStatus.COMPLETED && status == OrderStatus.READY && isDelivery());
        if (!status.canMoveTo(next) || wrongRoute) {
            throw new BusinessRuleException("Cannot change order status from " + status + " to " + next);
        }
        status = next;
    }

    public void attachPaymentReference(String reference) {
        this.paymentReference = reference;
    }

    public void markPaid(Instant now) {
        moveTo(OrderStatus.PAID);
        this.paidAt = now;
    }

    public void assignRider(User who) { this.rider = who; }

    public void markOutForDelivery(Instant now) {
        moveTo(OrderStatus.OUT_FOR_DELIVERY);
        this.outForDeliveryAt = now;
    }

    public void markDelivered(Instant now) {
        moveTo(OrderStatus.COMPLETED);
        this.deliveredAt = now;
    }

    /** A delivery company accepted the job. */
    public void externalDeliveryCreated(String externalId, String status, String trackingUrl) {
        this.deliveryExternalId = externalId;
        this.deliveryStatus = status;
        this.deliveryTrackingUrl = trackingUrl;
    }

    public void externalDeliveryStatus(String status) { this.deliveryStatus = status; }

    /** The delivery company cannot do it: our own riders take over. */
    public void useOwnRiders() {
        this.deliveryProvider = "OWN";
        this.deliveryExternalId = null;
        this.deliveryStatus = null;
        this.deliveryTrackingUrl = null;
    }

    public String getFulfilmentType() { return fulfilmentType; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public String getDeliveryPhone() { return deliveryPhone; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public String getDeliveryProvider() { return deliveryProvider; }
    public User getRider() { return rider; }
    public String getDeliveryExternalId() { return deliveryExternalId; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public String getDeliveryTrackingUrl() { return deliveryTrackingUrl; }
    public Instant getOutForDeliveryAt() { return outForDeliveryAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public Branch getBranch() { return branch; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPaidAt() { return paidAt; }
    public List<OrderItem> getItems() { return items; }
}
