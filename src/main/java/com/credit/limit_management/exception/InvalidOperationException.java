package com.credit.limit_management.exception;

/**
 * Exception thrown when an invalid operation is attempted.
 * For example, releasing more limit than what was used.
 */
public class InvalidOperationException extends RuntimeException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
