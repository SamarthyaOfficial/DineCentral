package com.dinecentral.chat;

import com.dinecentral.auth.AuthUser;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Plain HTTP read of a conversation (live messages travel over the WebSocket instead). Same access rules. */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chat;

    public ChatController(ChatService chat) {
        this.chat = chat;
    }

    @GetMapping("/orders/{orderId}/messages")
    public List<ChatMessageDto> history(@AuthenticationPrincipal AuthUser me, @PathVariable Long orderId) {
        return chat.open(me, orderId).history();
    }
}
