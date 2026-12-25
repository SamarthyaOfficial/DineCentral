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
        total = items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** The ONLY way to change status; illegal jumps throw. */
    public void moveTo(OrderStatus next) {
        if (!status.canMoveTo(next)) {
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
