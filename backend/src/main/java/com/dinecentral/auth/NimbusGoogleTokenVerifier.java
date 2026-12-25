package com.dinecentral.auth;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Verifies a Google ID token ourselves: the signature against Google's published keys, that it is not
 * expired, that Google issued it, and that it was made for OUR client id (otherwise a token from some
 * other website could be replayed here).
 */
@Component
public class NimbusGoogleTokenVerifier implements GoogleTokenVerifier {

    private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final NimbusJwtDecoder decoder;

    public NimbusGoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        if (clientId.isBlank()) {
            decoder = null;
            return;
        }
        decoder = NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
        OAuth2TokenValidator<Jwt> ours = jwt -> {
            List<String> audience = jwt.getAudience();
            boolean ok = ISSUERS.contains(String.valueOf(jwt.getClaims().get("iss")))
                    && audience != null && audience.contains(clientId.trim());
            return ok ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), ours));
    }

    @Override
    public Optional<Identity> verify(String idToken) {
        if (decoder == null) {
            return Optional.empty();
        }
        try {
            Jwt jwt = decoder.decode(idToken);
            if (!Boolean.parseBoolean(String.valueOf(jwt.getClaims().get("email_verified")))) {
                return Optional.empty();
            }
            String email = jwt.getClaimAsString("email");
            String name = jwt.getClaimAsString("name");
            return Optional.of(new Identity(jwt.getSubject(), email, name == null || name.isBlank() ? email : name));
        } catch (JwtException e) {
            return Optional.empty();
        }
    }
}
