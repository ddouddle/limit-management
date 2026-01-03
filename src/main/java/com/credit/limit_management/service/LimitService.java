package com.credit.limit_management.service;

import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.dto.LimitResponse;
import com.credit.limit_management.entity.LimitType;

import java.util.List;

/**
 * Service interface for limit management operations.
 */
public interface LimitService {

    /**
     * Initialize a new limit account for a user.
     *
     * @param request contains userId, limitType, and initial amount
     * @return the created limit account
     */
    LimitResponse initializeLimit(LimitRequest request);

    /**
     * Increase the total limit for a user's limit account.
     *
     * @param request contains userId, limitType, and amount to increase
     * @return the updated limit account
     */
    LimitResponse increaseLimit(LimitRequest request);

    /**
     * Decrease the total limit for a user's limit account.
     *
     * @param request contains userId, limitType, and amount to decrease
     * @return the updated limit account
     */
    LimitResponse decreaseLimit(LimitRequest request);

    /**
     * Occupy (use) a portion of the available limit.
     *
     * @param request contains userId, limitType, and amount to occupy
     * @return the updated limit account
     */
    LimitResponse occupyLimit(LimitRequest request);

    /**
     * Release (restore) a portion of the used limit.
     *
     * @param request contains userId, limitType, and amount to release
     * @return the updated limit account
     */
    LimitResponse releaseLimit(LimitRequest request);

    /**
     * Query a specific limit account by user ID and limit type.
     *
     * @param userId    the user ID
     * @param limitType the limit type
     * @return the limit account
     */
    LimitResponse queryLimit(Long userId, LimitType limitType);

    /**
     * Query all limit accounts for a user.
     *
     * @param userId the user ID
     * @return list of all limit accounts for the user
     */
    List<LimitResponse> queryAllLimits(Long userId);
}
