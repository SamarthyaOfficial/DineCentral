package com.dinecentral.config;

import com.dinecentral.delivery.DeliverySettings;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The few settings the website needs before anyone logs in. Nothing secret belongs here (a Google client id is public). */
@RestController
public class PublicConfigController {

    public record PublicConfig(String googleClientId, BigDecimal deliveryFee) {
    }

    private final String googleClientId;
    private final DeliverySettings delivery;

    public PublicConfigController(@Value("${app.google.client-id:}") String googleClientId, DeliverySettings delivery) {
        this.googleClientId = googleClientId.trim();
        this.delivery = delivery;
    }

    @GetMapping("/api/config")
    public PublicConfig config() {
        return new PublicConfig(googleClientId.isEmpty() ? null : googleClientId, delivery.fee());
    }
}
