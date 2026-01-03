package com.credit.limit_management.service.impl;

import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.dto.LimitResponse;
import com.credit.limit_management.entity.LimitAccount;
import com.credit.limit_management.entity.LimitType;
import com.credit.limit_management.exception.DuplicateLimitException;
import com.credit.limit_management.exception.InsufficientLimitException;
import com.credit.limit_management.exception.InvalidOperationException;
import com.credit.limit_management.exception.LimitNotFoundException;
import com.credit.limit_management.repository.LimitAccountRepository;
import com.credit.limit_management.service.LimitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of LimitService.
 * Provides business logic for limit management operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LimitServiceImpl implements LimitService {

    private final LimitAccountRepository limitAccountRepository;
    
    private static final int MAX_RETRY_ATTEMPTS = 3;

    @Override
    @Transactional
    public LimitResponse initializeLimit(LimitRequest request) {
        log.info("Initializing limit for user {} with type {} and amount {}",
                request.getUserId(), request.getLimitType(), request.getAmount());

        // Check if limit already exists
        if (limitAccountRepository.existsByUserIdAndLimitType(request.getUserId(), request.getLimitType())) {
            throw new DuplicateLimitException(request.getUserId(), request.getLimitType().name());
        }

        // Create new limit account
        LimitAccount account = LimitAccount.builder()
                .userId(request.getUserId())
                .limitType(request.getLimitType())
                .totalLimit(request.getAmount())
                .usedLimit(0.0)
                .availableLimit(request.getAmount())
                .build();

        try {
            LimitAccount saved = limitAccountRepository.save(account);
            log.info("Limit initialized successfully for user {} with type {}", 
                    request.getUserId(), request.getLimitType());
            return LimitResponse.fromEntity(saved);
        } catch (DataIntegrityViolationException e) {
            // Handle race condition: another thread inserted the same record
            log.warn("Concurrent insert detected for user {} with type {}", 
                    request.getUserId(), request.getLimitType());
            throw new DuplicateLimitException(request.getUserId(), request.getLimitType().name());
        }
    }

    @Override
    @Transactional
    public LimitResponse increaseLimit(LimitRequest request) {
        log.info("Increasing limit for user {} with type {} by amount {}",
                request.getUserId(), request.getLimitType(), request.getAmount());

        return executeWithRetry(() -> {
            LimitAccount account = findAccount(request.getUserId(), request.getLimitType());

            // Increase total limit and available limit
            account.setTotalLimit(account.getTotalLimit() + request.getAmount());
            account.setAvailableLimit(account.getAvailableLimit() + request.getAmount());

            LimitAccount saved = limitAccountRepository.save(account);
            log.info("Limit increased successfully. New total: {}, available: {}",
                    saved.getTotalLimit(), saved.getAvailableLimit());

            return LimitResponse.fromEntity(saved);
        }, "increaseLimit");
    }

    @Override
    @Transactional
    public LimitResponse decreaseLimit(LimitRequest request) {
        log.info("Decreasing limit for user {} with type {} by amount {}",
                request.getUserId(), request.getLimitType(), request.getAmount());

        return executeWithRetry(() -> {
            LimitAccount account = findAccount(request.getUserId(), request.getLimitType());

            // Check if decrease amount exceeds available limit
            if (request.getAmount() > account.getAvailableLimit()) {
                throw new InsufficientLimitException(request.getAmount(), account.getAvailableLimit());
            }

            // Decrease total limit and available limit
            account.setTotalLimit(account.getTotalLimit() - request.getAmount());
            account.setAvailableLimit(account.getAvailableLimit() - request.getAmount());

            LimitAccount saved = limitAccountRepository.save(account);
            log.info("Limit decreased successfully. New total: {}, available: {}",
                    saved.getTotalLimit(), saved.getAvailableLimit());

            return LimitResponse.fromEntity(saved);
        }, "decreaseLimit");
    }

    @Override
    @Transactional
    public LimitResponse occupyLimit(LimitRequest request) {
        log.info("Occupying limit for user {} with type {} by amount {}",
                request.getUserId(), request.getLimitType(), request.getAmount());

        return executeWithRetry(() -> {
            LimitAccount account = findAccount(request.getUserId(), request.getLimitType());

            // Check if occupy amount exceeds available limit
            if (request.getAmount() > account.getAvailableLimit()) {
                throw new InsufficientLimitException(request.getAmount(), account.getAvailableLimit());
            }

            // Occupy: increase used limit, decrease available limit
            account.setUsedLimit(account.getUsedLimit() + request.getAmount());
            account.setAvailableLimit(account.getAvailableLimit() - request.getAmount());

            LimitAccount saved = limitAccountRepository.save(account);
            log.info("Limit occupied successfully. Used: {}, available: {}",
                    saved.getUsedLimit(), saved.getAvailableLimit());

            return LimitResponse.fromEntity(saved);
        }, "occupyLimit");
    }

    @Override
    @Transactional
    public LimitResponse releaseLimit(LimitRequest request) {
        log.info("Releasing limit for user {} with type {} by amount {}",
                request.getUserId(), request.getLimitType(), request.getAmount());

        return executeWithRetry(() -> {
            LimitAccount account = findAccount(request.getUserId(), request.getLimitType());

            // Check if release amount exceeds used limit
            if (request.getAmount() > account.getUsedLimit()) {
                throw new InvalidOperationException(
                        String.format("Cannot release %.2f, only %.2f is currently used",
                                request.getAmount(), account.getUsedLimit()));
            }

            // Release: decrease used limit, increase available limit
            account.setUsedLimit(account.getUsedLimit() - request.getAmount());
            account.setAvailableLimit(account.getAvailableLimit() + request.getAmount());

            LimitAccount saved = limitAccountRepository.save(account);
            log.info("Limit released successfully. Used: {}, available: {}",
                    saved.getUsedLimit(), saved.getAvailableLimit());

            return LimitResponse.fromEntity(saved);
        }, "releaseLimit");
    }

    @Override
    @Transactional(readOnly = true)
    public LimitResponse queryLimit(Long userId, LimitType limitType) {
        log.info("Querying limit for user {} with type {}", userId, limitType);

        LimitAccount account = limitAccountRepository.findByUserIdAndLimitType(userId, limitType)
                .orElseThrow(() -> new LimitNotFoundException(userId, limitType.name()));

        return LimitResponse.fromEntity(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LimitResponse> queryAllLimits(Long userId) {
        log.info("Querying all limits for user {}", userId);

        List<LimitAccount> accounts = limitAccountRepository.findByUserId(userId);

        return accounts.stream()
                .map(LimitResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Find limit account by user ID and limit type.
     */
    private LimitAccount findAccount(Long userId, LimitType limitType) {
        return limitAccountRepository.findByUserIdAndLimitType(userId, limitType)
                .orElseThrow(() -> new LimitNotFoundException(userId, limitType.name()));
    }

    /**
     * Execute operation with retry on optimistic locking failure.
     * Uses the @Version field in LimitAccount for optimistic locking.
     */
    private LimitResponse executeWithRetry(RetryableOperation operation, String operationName) {
        int attempts = 0;
        while (attempts < MAX_RETRY_ATTEMPTS) {
            try {
                return operation.execute();
            } catch (ObjectOptimisticLockingFailureException e) {
                attempts++;
                log.warn("Optimistic locking failure for {}, attempt {}/{}", 
                        operationName, attempts, MAX_RETRY_ATTEMPTS);
                if (attempts >= MAX_RETRY_ATTEMPTS) {
                    log.error("Max retry attempts reached for {}", operationName);
                    throw new InvalidOperationException(
                            "Operation failed due to concurrent modification. Please try again.");
                }
                // Small delay before retry
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new InvalidOperationException("Operation interrupted");
                }
            }
        }
        throw new InvalidOperationException("Unexpected error in retry logic");
    }

    /**
     * Functional interface for retryable operations.
     */
    @FunctionalInterface
    private interface RetryableOperation {
        LimitResponse execute();
    }
}
