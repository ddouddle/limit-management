package com.credit.limit_management.scheduler;

import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.dto.LimitResponse;
import com.credit.limit_management.entity.LimitType;
import com.credit.limit_management.exception.DuplicateLimitException;
import com.credit.limit_management.exception.InsufficientLimitException;
import com.credit.limit_management.exception.InvalidOperationException;
import com.credit.limit_management.exception.LimitNotFoundException;
import com.credit.limit_management.service.LimitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Scheduled task to simulate multi-user limit operations.
 * Runs periodically to perform random limit operations for different users.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class LimitScheduledTask {

    private final LimitService limitService;
    private final Random random = new Random();
    private final AtomicInteger taskCounter = new AtomicInteger(0);

    // Simulated user IDs
    private static final Long[] USER_IDS = {1L, 2L, 3L, 4L, 5L};
    
    // Available limit types
    private static final LimitType[] LIMIT_TYPES = LimitType.values();

    // Operation types
    private enum OperationType {
        INIT, INCREASE, DECREASE, OCCUPY, RELEASE
    }

    /**
     * Scheduled task that runs every 10 seconds.
     * Simulates random limit operations for random users.
     */
    @Scheduled(fixedRate = 10000)
    public void simulateUserOperations() {
        int taskId = taskCounter.incrementAndGet();
        log.info("========== Scheduled Task #{} Started ==========", taskId);

        // Randomly select user and limit type
        Long userId = getRandomUserId();
        LimitType limitType = getRandomLimitType();
        OperationType operation = getRandomOperation();
        Double amount = getRandomAmount();

        log.info("Task #{}: User={}, LimitType={}, Operation={}, Amount={}",
                taskId, userId, limitType, operation, String.format("%.2f", amount));

        try {
            LimitResponse response = executeOperation(userId, limitType, operation, amount);
            if (response != null) {
                log.info("Task #{}: Success - Total={}, Used={}, Available={}",
                        taskId, 
                        String.format("%.2f", response.getTotalLimit()), 
                        String.format("%.2f", response.getUsedLimit()), 
                        String.format("%.2f", response.getAvailableLimit()));
            }
        } catch (DuplicateLimitException e) {
            log.info("Task #{}: Limit already exists, skipping INIT", taskId);
        } catch (LimitNotFoundException e) {
            log.info("Task #{}: Limit not found, trying to initialize first", taskId);
            tryInitializeAndRetry(userId, limitType, operation, amount, taskId);
        } catch (InsufficientLimitException e) {
            log.info("Task #{}: Insufficient limit - {}", taskId, e.getMessage());
        } catch (InvalidOperationException e) {
            log.info("Task #{}: Invalid operation - {}", taskId, e.getMessage());
        } catch (Exception e) {
            log.error("Task #{}: Unexpected error - {}", taskId, e.getMessage());
        }

        log.info("========== Scheduled Task #{} Finished ==========", taskId);
    }

    /**
     * Execute the specified operation.
     */
    private LimitResponse executeOperation(Long userId, LimitType limitType, OperationType operation, Double amount) {
        LimitRequest request = LimitRequest.builder()
                .userId(userId)
                .limitType(limitType)
                .amount(amount)
                .build();

        return switch (operation) {
            case INIT -> {
                log.debug("Executing INIT: Creating new limit account");
                yield limitService.initializeLimit(request);
            }
            case INCREASE -> {
                log.debug("Executing INCREASE: Increasing limit");
                yield limitService.increaseLimit(request);
            }
            case DECREASE -> {
                log.debug("Executing DECREASE: Decreasing limit");
                yield limitService.decreaseLimit(request);
            }
            case OCCUPY -> {
                log.debug("Executing OCCUPY: Occupying limit");
                yield limitService.occupyLimit(request);
            }
            case RELEASE -> {
                log.debug("Executing RELEASE: Releasing limit");
                yield limitService.releaseLimit(request);
            }
        };
    }

    /**
     * Try to initialize limit and retry the original operation.
     */
    private void tryInitializeAndRetry(Long userId, LimitType limitType, OperationType operation, Double amount, int taskId) {
        if (operation == OperationType.INIT) {
            return;
        }

        try {
            // Initialize with a default amount
            LimitRequest initRequest = LimitRequest.builder()
                    .userId(userId)
                    .limitType(limitType)
                    .amount(10000.0)
                    .build();
            limitService.initializeLimit(initRequest);
            log.info("Task #{}: Initialized new limit with amount 10000.0", taskId);

            // Retry original operation
            LimitResponse response = executeOperation(userId, limitType, operation, amount);
            if (response != null) {
                log.info("Task #{}: Retry Success - Total={}, Used={}, Available={}",
                        taskId,
                        String.format("%.2f", response.getTotalLimit()),
                        String.format("%.2f", response.getUsedLimit()),
                        String.format("%.2f", response.getAvailableLimit()));
            }
        } catch (Exception e) {
            log.warn("Task #{}: Retry failed - {}", taskId, e.getMessage());
        }
    }

    /**
     * Get a random user ID from the simulated users.
     */
    private Long getRandomUserId() {
        return USER_IDS[random.nextInt(USER_IDS.length)];
    }

    /**
     * Get a random limit type.
     */
    private LimitType getRandomLimitType() {
        return LIMIT_TYPES[random.nextInt(LIMIT_TYPES.length)];
    }

    /**
     * Get a random operation type.
     * INIT has lower probability since it can only succeed once per user/type.
     */
    private OperationType getRandomOperation() {
        int rand = random.nextInt(100);
        if (rand < 10) {
            return OperationType.INIT;
        } else if (rand < 30) {
            return OperationType.INCREASE;
        } else if (rand < 50) {
            return OperationType.DECREASE;
        } else if (rand < 75) {
            return OperationType.OCCUPY;
        } else {
            return OperationType.RELEASE;
        }
    }

    /**
     * Get a random amount between 100 and 1000.
     */
    private Double getRandomAmount() {
        return Math.round((100.0 + random.nextDouble() * 900.0) * 100.0) / 100.0;
    }
}
