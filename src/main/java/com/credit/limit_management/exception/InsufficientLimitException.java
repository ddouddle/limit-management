package com.credit.limit_management.exception;

/**
 * Exception thrown when there is insufficient available limit for an operation.
 */
public class InsufficientLimitException extends RuntimeException {

    public InsufficientLimitException(String message) {
        super(message);
    }

    public InsufficientLimitException(Double required, Double available) {
        super(String.format("Insufficient limit: required %.2f, available %.2f", required, available));
    }
}
