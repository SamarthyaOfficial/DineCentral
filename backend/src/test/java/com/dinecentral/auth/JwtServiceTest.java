package com.dinecentral.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dinecentral.user.Role;
import com.dinecentral.user.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit tests for token creation/verification. A fixed Clock lets us test expiry with no sleeping. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-long-enough-123456";
    private static final Instant T0 = Instant.parse("2026-01-01T12:00:00Z");

    private static Clock at(Instant t) {
        return Clock.fixed(t, ZoneOffset.UTC);
    }

    private static JwtService service(String secret, Instant now) {
        return new JwtService(new JwtProperties(secret, 60), at(now));
    }

    private static User manager() {
        User u = new User("m@x.com", "hash", "Mia", Role.MANAGER);
        ReflectionTestUtils.setField(u, "id", 7L);
        return u;
    }

    @Test
    void roundTripPreservesIdAndRole() {
        JwtService jwt = service(SECRET, T0);
        AuthUser result = jwt.verify(jwt.generate(manager())).orElseThrow();
        assertThat(result).isEqualTo(new AuthUser(7L, Role.MANAGER));
    }

    @Test
    void expiredTokenIsRejected() {
        String token = service(SECRET, T0).generate(manager());
        JwtService later = service(SECRET, T0.plusSeconds(61 * 60)); // 61 minutes later
        assertThat(later.verify(token)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String forged = service("another-secret-that-is-also-long-enough-99", T0).generate(manager());
        assertThat(service(SECRET, T0).verify(forged)).isEmpty();
    }

    @Test
    void tamperedPayloadIsRejected() {
        JwtService jwt = service(SECRET, T0);
        String[] parts = jwt.generate(manager()).split("\\.");
        // swap in a different (unsigned) payload but keep the old signature
        String evilPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"1\",\"role\":\"MANAGER\"}".getBytes());
        assertThat(jwt.verify(parts[0] + "." + evilPayload + "." + parts[2])).isEmpty();
    }

    @Test
    void garbageIsRejectedWithoutThrowing() {
        assertThat(service(SECRET, T0).verify("not.a.jwt")).isEmpty();
    }

    @Test
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> service("too-short", T0))
                .isInstanceOf(IllegalStateException.class);
    }
}
