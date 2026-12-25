package com.dinecentral.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * DoorDash Drive (a delivery-only service: they send a rider, the customer stays in OUR app).
 * With test-mode keys no real rider comes; DoorDash's simulator moves the delivery along.
 *
 * Each call carries a short-lived token signed with our secret (header "dd-ver: DD-JWT-V1").
 */
@Component
public class DoorDashClient {

    private static final Logger log = LoggerFactory.getLogger(DoorDashClient.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    public record Delivery(String status, String trackingUrl) {
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String baseUrl;
    private final String developerId;
    private final String keyId;
    private final String signingSecret;

    public DoorDashClient(@Value("${app.delivery.doordash.base-url:https://openapi.doordash.com}") String baseUrl,
                          @Value("${app.delivery.doordash.developer-id:}") String developerId,
                          @Value("${app.delivery.doordash.key-id:}") String keyId,
                          @Value("${app.delivery.doordash.signing-secret:}") String signingSecret) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.developerId = developerId.trim();
        this.keyId = keyId.trim();
        this.signingSecret = signingSecret.trim();
    }

    public boolean configured() {
        return !developerId.isEmpty() && !keyId.isEmpty() && !signingSecret.isEmpty();
    }

    public Optional<Delivery> create(String externalId, String pickupAddress, String pickupName, String pickupPhone,
                                     String dropoffAddress, String dropoffPhone, long orderValueCents) {
        ObjectNode body = JSON.createObjectNode()
                .put("external_delivery_id", externalId)
                .put("pickup_address", pickupAddress)
                .put("pickup_business_name", pickupName)
                .put("pickup_phone_number", phone(pickupPhone))
                .put("dropoff_address", dropoffAddress)
                .put("dropoff_phone_number", phone(dropoffPhone))
                .put("order_value", orderValueCents);
        return call(request("/drive/v2/deliveries").POST(HttpRequest.BodyPublishers.ofString(body.toString())));
    }

    public Optional<Delivery> get(String externalId) {
        return call(request("/drive/v2/deliveries/" + externalId).GET());
    }

    /** DoorDash wants numbers like +14155550100: digits with a leading plus. */
    static String phone(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        return "+" + (digits.length() == 10 && !raw.trim().startsWith("+") ? "1" + digits : digits);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + token(Instant.now()))
                .header("Content-Type", "application/json");
    }

    private Optional<Delivery> call(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                // DoorDash explains what was wrong (bad address...). No customer details are logged.
                log.warn("DoorDash answered HTTP {}", response.statusCode());
                return Optional.empty();
            }
            JsonNode body = JSON.readTree(response.body());
            return Optional.of(new Delivery(body.path("delivery_status").asText(""), body.path("tracking_url").asText(null)));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("DoorDash call failed ({})", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    String token(Instant now) {
        try {
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("alg", "HS256");
            header.put("typ", "JWT");
            header.put("dd-ver", "DD-JWT-V1");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("aud", "doordash");
            claims.put("iss", developerId);
            claims.put("kid", keyId);
            claims.put("iat", now.getEpochSecond());
            claims.put("exp", now.plusSeconds(300).getEpochSecond());
            String unsigned = B64.encodeToString(JSON.writeValueAsBytes(header)) + "." + B64.encodeToString(JSON.writeValueAsBytes(claims));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(decodeSecret(signingSecret), "HmacSHA256"));
            return unsigned + "." + B64.encodeToString(mac.doFinal(unsigned.getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign the DoorDash token: check DOORDASH_SIGNING_SECRET", e);
        }
    }

    private static byte[] decodeSecret(String secret) {
        String urlSafe = secret.replace('+', '-').replace('/', '_').replaceAll("=+$", "");
        return Base64.getUrlDecoder().decode(urlSafe);
    }
}
