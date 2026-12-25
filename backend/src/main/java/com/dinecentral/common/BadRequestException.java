package com.dinecentral.common;

/** Maps to HTTP 400: the request itself is malformed (e.g. an unknown filter value). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
