package com.dinecentral.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed config bound from `app.jwt.*` in application.yml (which reads environment variables).
 * A record + @ConfigurationProperties beats scattered @Value strings: one validated object.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
