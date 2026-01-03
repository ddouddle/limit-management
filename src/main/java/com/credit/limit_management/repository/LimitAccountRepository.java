package com.credit.limit_management.repository;

import com.credit.limit_management.entity.LimitAccount;
import com.credit.limit_management.entity.LimitType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for LimitAccount entity.
 * Provides CRUD operations and custom query methods.
 * Uses optimistic locking via @Version field for concurrency control.
 */
@Repository
public interface LimitAccountRepository extends JpaRepository<LimitAccount, Long> {

    /**
     * Find a limit account by user ID and limit type.
     *
     * @param userId    the user ID
     * @param limitType the limit type
     * @return optional containing the limit account if found
     */
    Optional<LimitAccount> findByUserIdAndLimitType(Long userId, LimitType limitType);

    /**
     * Find all limit accounts for a specific user.
     *
     * @param userId the user ID
     * @return list of limit accounts for the user
     */
    List<LimitAccount> findByUserId(Long userId);

    /**
     * Check if a limit account exists for a user and limit type.
     *
     * @param userId    the user ID
     * @param limitType the limit type
     * @return true if exists, false otherwise
     */
    boolean existsByUserIdAndLimitType(Long userId, LimitType limitType);
}
