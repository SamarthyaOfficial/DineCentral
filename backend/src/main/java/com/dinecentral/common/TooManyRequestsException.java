package com.dinecentral.common;

/** The caller is asking too often. Maps to HTTP 429. */
public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException(String message) {
        super(message);
    }
}
