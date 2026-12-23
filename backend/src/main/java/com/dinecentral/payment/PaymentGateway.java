package com.dinecentral.payment;

import java.util.List;

/**
 * Our OWN abstraction over "something that takes payments". The rest of the app depends on
 * this interface, never on Stripe classes. Benefits: (1) a fresh clone works with no Stripe
 * account (mock implementation), (2) tests don't call the network, (3) switching provider
 * later touches one class. This is the "Dependency Inversion" idea: depend on abstractions.
 */
public interface PaymentGateway {

    /** "stripe" or "mock": shown to the UI so test-mode payments are clearly labelled. */
    String provider();

    CheckoutSession createCheckout(CheckoutRequest request);

    /** Ask the PROVIDER (not the browser) whether this session has really been paid. */
    boolean isPaid(String reference);

    /** Amounts are in integer cents, as payment APIs expect (no floating point). */
    record CheckoutRequest(Long orderId, List<Line> lines, String successUrl, String cancelUrl) {
        public record Line(String name, long unitAmountCents, long quantity) {
        }
    }

    record CheckoutSession(String reference, String url) {
    }
}
