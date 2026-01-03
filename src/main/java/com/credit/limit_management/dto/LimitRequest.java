package com.credit.limit_management.dto;

import com.credit.limit_management.entity.LimitType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for limit operations.
 * Used for initializing, increasing, decreasing, occupying, and releasing limits.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LimitRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Limit type is required")
    private LimitType limitType;

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
}
