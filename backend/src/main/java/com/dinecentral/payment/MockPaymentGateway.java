package com.dinecentral.payment;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * DEFAULT gateway when no Stripe key is configured. It "pays" instantly: the checkout URL is
 * simply the success URL. No money, no card, no network. The UI labels it as test mode.
 * It exists so the full order flow works and is testable on any fresh clone.
 */
@Component
@ConditionalOnProperty(prefix = "app.payments", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {

    private static final String PREFIX = "mock_";

    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public CheckoutSession createCheckout(CheckoutRequest request) {
        String reference = PREFIX + UUID.randomUUID();
        return new CheckoutSession(reference, request.successUrl().replace("{CHECKOUT_SESSION_ID}", reference));
    }

    @Override
    public boolean isPaid(String reference) {
        return reference != null && reference.startsWith(PREFIX);
    }
}
