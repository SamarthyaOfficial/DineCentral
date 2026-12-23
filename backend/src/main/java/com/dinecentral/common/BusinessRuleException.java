package com.dinecentral.common;

/** Maps to HTTP 422: well-formed request that breaks a business rule (e.g. illegal status jump). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
