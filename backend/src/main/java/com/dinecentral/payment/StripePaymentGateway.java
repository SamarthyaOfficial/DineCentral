package com.dinecentral.payment;

import com.dinecentral.common.PaymentException;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real Stripe Checkout (TEST mode with an sk_test_... key). Stripe hosts the payment page, so
 * card numbers never reach our server. We create a Session, redirect the browser to its URL,
 * and later ask Stripe whether it was paid.
 *
 * Production systems also listen for WEBHOOKS (Stripe -> our server) so an order gets marked
 * paid even if the user closes the tab before returning. Webhooks need a public URL (or the
 * Stripe CLI locally), so this project verifies by API call on return instead. See decision 0008.
 */
@Component
@ConditionalOnProperty(prefix = "app.payments", name = "provider", havingValue = "stripe")
public class StripePaymentGateway implements PaymentGateway {

    public StripePaymentGateway(@Value("${app.payments.stripe-secret-key:}") String secretKey) {
        if (secretKey == null || !secretKey.startsWith("sk_test_")) {
            // Fail fast, and refuse live keys: this project is TEST mode only.
            throw new IllegalStateException("PAYMENT_PROVIDER=stripe requires STRIPE_SECRET_KEY to be an sk_test_... key");
        }
        Stripe.apiKey = secretKey;
    }

    @Override
    public String provider() {
        return "stripe";
    }

    @Override
    public CheckoutSession createCheckout(CheckoutRequest request) {
        SessionCreateParams.Builder params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(request.successUrl()) // Stripe replaces {CHECKOUT_SESSION_ID}
                .setCancelUrl(request.cancelUrl())
                .putMetadata("order_id", String.valueOf(request.orderId()));

        for (var line : request.lines()) {
            params.addLineItem(SessionCreateParams.LineItem.builder()
                    .setQuantity(line.quantity())
                    .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                            .setCurrency("usd")
                            .setUnitAmount(line.unitAmountCents())
                            .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                    .setName(line.name())
                                    .build())
                            .build())
                    .build());
        }
        try {
            Session session = Session.create(params.build());
            return new CheckoutSession(session.getId(), session.getUrl());
        } catch (StripeException e) {
            throw new PaymentException("Stripe checkout creation failed", e);
        }
    }

    @Override
    public boolean isPaid(String reference) {
        try {
            return "paid".equals(Session.retrieve(reference).getPaymentStatus());
        } catch (StripeException e) {
            throw new PaymentException("Stripe session lookup failed", e);
        }
    }
}
