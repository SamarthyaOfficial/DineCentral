package com.dinecentral.common;

/** The payment provider failed or was unreachable. Maps to HTTP 502 (bad gateway). */
public class PaymentException extends RuntimeException {

    public PaymentException(String message, Throwable cause) {
        super(message, cause);
    }
}
