package com.dinecentral.config;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The website addresses that may talk to this backend from a browser: where the website is hosted
 * (FRONTEND_URL, e.g. the Vercel address), the backend's own public address, and local development.
 * Used for both the API (CORS) and the chat WebSocket.
 */
@Component
public class AllowedOrigins {

    private final List<String> origins;

    public AllowedOrigins(@Value("${app.frontend-url}") String frontendUrl, @Value("${RENDER_EXTERNAL_URL:}") String ownUrl) {
        Set<String> all = new LinkedHashSet<>();
        for (String url : new String[]{frontendUrl, ownUrl, "http://localhost:5173", "http://127.0.0.1:5173"}) {
            String clean = url.trim().replaceAll("/+$", ""); // an Origin header never ends with a slash
            if (!clean.isEmpty()) {
                all.add(clean);
            }
        }
        this.origins = List.copyOf(all);
    }

    public List<String> list() {
        return origins;
    }
}
