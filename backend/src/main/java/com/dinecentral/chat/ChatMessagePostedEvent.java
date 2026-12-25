package com.dinecentral.chat;

/** "A chat message was saved." Heard only AFTER the transaction commits, like the order events. */
public record ChatMessagePostedEvent(ChatMessageDto message, Long branchId) {
}
