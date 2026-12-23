package com.dinecentral.common;

/** Maps to HTTP 401: credentials were missing or wrong. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
