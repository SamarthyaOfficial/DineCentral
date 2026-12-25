package com.dinecentral.common;

/** The smart-search machinery (embedding model / vector query) failed. Maps to HTTP 503. */
public class SearchUnavailableException extends RuntimeException {

    public SearchUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
