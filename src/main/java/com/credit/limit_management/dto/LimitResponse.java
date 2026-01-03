package com.credit.limit_management.dto;

import com.credit.limit_management.entity.LimitAccount;
import com.credit.limit_management.entity.LimitType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for limit queries.
 * Contains all limit account information.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LimitResponse {

    private Long id;
    private Long userId;
    private LimitType limitType;
    private Double totalLimit;
    private Double usedLimit;
    private Double availableLimit;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Convert LimitAccount entity to LimitResponse DTO.
     *
     * @param account the limit account entity
     * @return the limit response DTO
     */
    public static LimitResponse fromEntity(LimitAccount account) {
        return LimitResponse.builder()
                .id(account.getId())
                .userId(account.getUserId())
                .limitType(account.getLimitType())
                .totalLimit(account.getTotalLimit())
                .usedLimit(account.getUsedLimit())
                .availableLimit(account.getAvailableLimit())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
