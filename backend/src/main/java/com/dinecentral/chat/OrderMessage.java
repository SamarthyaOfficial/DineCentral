package com.dinecentral.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** One chat message about an order. The sender's name and role are copied in, so history stays readable if an account changes. */
@Entity
@Table(name = "order_messages")
public class OrderMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    @Column(name = "sender_role", nullable = false)
    private String senderRole;

    @Column(name = "sender_name", nullable = false)
    private String senderName;

    @Column(nullable = false)
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OrderMessage() {
    }

    public OrderMessage(Long orderId, Long senderId, String senderRole, String senderName, String body, Instant createdAt) {
        this.orderId = orderId;
        this.senderId = senderId;
        this.senderRole = senderRole;
        this.senderName = senderName;
        this.body = body;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getSenderId() { return senderId; }
    public String getSenderRole() { return senderRole; }
    public String getSenderName() { return senderName; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
