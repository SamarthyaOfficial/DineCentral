package com.dinecentral.common;

/** Thrown by services when something doesn't exist. The handler below maps it to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
