package com.dinecentral.order;

import jakarta.validation.constraints.NotBlank;

/** The payment-session reference the browser got back from the payment page. */
public record ConfirmPaymentRequest(@NotBlank String reference) {
}
