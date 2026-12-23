package com.dinecentral.order;

/** Where to send the browser to pay, and which payment provider is active (stripe or mock). */
public record CheckoutResponse(String checkoutUrl, String provider) {
}
