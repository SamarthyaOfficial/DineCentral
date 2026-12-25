package com.dinecentral.delivery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

/** A local server stands in for DoorDash. This checks what WE send; only real keys prove DoorDash accepts it. */
class DoorDashClientTest {

    private static final byte[] KEY = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final String SECRET = Base64.getUrlEncoder().withoutPadding().encodeToString(KEY);
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void signsATokenDoorDashCanVerify() throws Exception {
        String token = new DoorDashClient("http://unused", "dev-1", "key-1", SECRET).token(Instant.ofEpochSecond(1000));
        String[] parts = token.split("\\.");
        JsonNode header = json.readTree(Base64.getUrlDecoder().decode(parts[0]));
        JsonNode claims = json.readTree(Base64.getUrlDecoder().decode(parts[1]));
        assertThat(header.get("dd-ver").asText()).isEqualTo("DD-JWT-V1");
        assertThat(claims.get("aud").asText()).isEqualTo("doordash");
        assertThat(claims.get("iss").asText()).isEqualTo("dev-1");
        assertThat(claims.get("kid").asText()).isEqualTo("key-1");
        assertThat(claims.get("exp").asLong()).isEqualTo(1300);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY, "HmacSHA256"));
        assertThat(parts[2]).isEqualTo(Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII))));
    }

    @Test
    void createsADeliveryAndReadsTheAnswer() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> body = new AtomicReference<>();
        server.createContext("/drive/v2/deliveries", ex -> {
            body.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = "{\"delivery_status\":\"created\",\"tracking_url\":\"https://track.example/1\"}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        try {
            var client = new DoorDashClient("http://127.0.0.1:" + server.getAddress().getPort(), "d", "k", SECRET);
            var result = client.create("ext-1", "1 Pickup St", "Branch", "+1 555 0100", "2 Drop St", "(415) 555-0123", 1650);
            assertThat(result).isPresent();
            assertThat(result.get().status()).isEqualTo("created");
            JsonNode sent = json.readTree(body.get());
            assertThat(sent.get("external_delivery_id").asText()).isEqualTo("ext-1");
            assertThat(sent.get("dropoff_phone_number").asText()).isEqualTo("+14155550123");
            assertThat(sent.get("order_value").asLong()).isEqualTo(1650);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void isOffUntilAllThreeKeysAreSet() {
        assertThat(new DoorDashClient("http://x", "d", "", SECRET).configured()).isFalse();
    }
}
