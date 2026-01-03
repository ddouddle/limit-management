package com.credit.limit_management.exception;

/**
 * Exception thrown when attempting to create a duplicate limit account.
 * Each user can only have one limit account per limit type.
 */
public class DuplicateLimitException extends RuntimeException {

    public DuplicateLimitException(String message) {
        super(message);
    }

    public DuplicateLimitException(Long userId, String limitType) {
        super(String.format("Limit already exists for user %d with type %s", userId, limitType));
    }
}
