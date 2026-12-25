package com.dinecentral.delivery;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Delivery fee and who delivers. "doordash" is only used when its keys are configured. */
@Component
public class DeliverySettings {

    private final BigDecimal fee;
    private final String provider;

    public DeliverySettings(@Value("${app.delivery.fee:3.50}") BigDecimal fee,
                            @Value("${app.delivery.provider:own}") String provider,
                            DoorDashClient doorDash) {
        this.fee = fee;
        this.provider = "doordash".equalsIgnoreCase(provider.trim()) && doorDash.configured() ? "DOORDASH" : "OWN";
    }

    public BigDecimal fee() {
        return fee;
    }

    /** "OWN" or "DOORDASH": who delivers new orders. */
    public String provider() {
        return provider;
    }
}
