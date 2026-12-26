package com.dinecentral.chat;

import com.dinecentral.config.AllowedOrigins;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** Registers the chat WebSocket at /ws/chat. Only our own website may open it (origin check). */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler handler;
    private final AllowedOrigins origins;

    public WebSocketConfig(ChatWebSocketHandler handler, AllowedOrigins origins) {
        this.handler = handler;
        this.origins = origins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // A WebSocket is not covered by the browser's normal cross-site rules, so we check the Origin header ourselves.
        registry.addHandler(handler, "/ws/chat").setAllowedOrigins(origins.list().toArray(String[]::new));
    }
}
