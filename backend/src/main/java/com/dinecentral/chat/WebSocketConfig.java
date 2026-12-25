package com.dinecentral.chat;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** Registers the chat WebSocket at /ws/chat. Only our own website may open it (origin check). */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler handler;
    private final String frontendUrl;

    public WebSocketConfig(ChatWebSocketHandler handler, @Value("${app.frontend-url}") String frontendUrl) {
        this.handler = handler;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // A WebSocket is not covered by the browser's normal cross-site rules, so we check the Origin header ourselves.
        List<String> origins = List.of(frontendUrl, "http://localhost:5173", "http://127.0.0.1:5173");
        registry.addHandler(handler, "/ws/chat").setAllowedOrigins(origins.toArray(String[]::new));
    }
}
