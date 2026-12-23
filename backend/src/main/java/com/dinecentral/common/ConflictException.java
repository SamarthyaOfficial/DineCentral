package com.dinecentral.common;

/** Maps to HTTP 409: the request is valid but clashes with current state (e.g. email taken). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
