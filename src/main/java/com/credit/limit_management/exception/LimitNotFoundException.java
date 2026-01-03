package com.credit.limit_management.exception;

/**
 * Exception thrown when a limit account is not found.
 */
public class LimitNotFoundException extends RuntimeException {

    public LimitNotFoundException(String message) {
        super(message);
    }

    public LimitNotFoundException(Long userId, String limitType) {
        super(String.format("Limit not found for user %d with type %s", userId, limitType));
    }
}
