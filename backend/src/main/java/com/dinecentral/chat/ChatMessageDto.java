package com.dinecentral.chat;

import java.time.Instant;

public record ChatMessageDto(Long id, Long orderId, Long senderId, String senderRole, String senderName, String body, Instant createdAt) {

    static ChatMessageDto from(OrderMessage m) {
        return new ChatMessageDto(m.getId(), m.getOrderId(), m.getSenderId(), m.getSenderRole(), m.getSenderName(), m.getBody(), m.getCreatedAt());
    }
}
