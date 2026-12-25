package com.dinecentral.chat;

import java.time.Instant;

public record ChatMessageDto(Long id, Long orderId, String senderRole, String senderName, String body, Instant createdAt) {

    static ChatMessageDto from(OrderMessage m) {
        return new ChatMessageDto(m.getId(), m.getOrderId(), m.getSenderRole(), m.getSenderName(), m.getBody(), m.getCreatedAt());
    }
}
