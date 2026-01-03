package com.credit.limit_management.service;

import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.dto.LimitResponse;
import com.credit.limit_management.entity.LimitAccount;
import com.credit.limit_management.entity.LimitType;
import com.credit.limit_management.exception.DuplicateLimitException;
import com.credit.limit_management.exception.InsufficientLimitException;
import com.credit.limit_management.exception.InvalidOperationException;
import com.credit.limit_management.exception.LimitNotFoundException;
import com.credit.limit_management.repository.LimitAccountRepository;
import com.credit.limit_management.service.impl.LimitServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for LimitService.
 */
@ExtendWith(MockitoExtension.class)
class LimitServiceTest {

    @Mock
    private LimitAccountRepository limitAccountRepository;

    @InjectMocks
    private LimitServiceImpl limitService;

    private LimitAccount testAccount;
    private LimitRequest testRequest;

    @BeforeEach
    void setUp() {
        testAccount = LimitAccount.builder()
                .id(1L)
                .userId(1L)
                .limitType(LimitType.CREDIT)
                .totalLimit(10000.0)
                .usedLimit(2000.0)
                .availableLimit(8000.0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .version(0L)
                .build();

        testRequest = LimitRequest.builder()
                .userId(1L)
                .limitType(LimitType.CREDIT)
                .amount(1000.0)
                .build();
    }

    @Nested
    @DisplayName("Initialize Limit Tests")
    class InitializeLimitTests {

        @Test
        @DisplayName("Should initialize limit successfully")
        void initializeLimit_Success() {
            // Given
            when(limitAccountRepository.existsByUserIdAndLimitType(1L, LimitType.CREDIT)).thenReturn(false);
            when(limitAccountRepository.save(any(LimitAccount.class))).thenAnswer(invocation -> {
                LimitAccount account = invocation.getArgument(0);
                account.setId(1L);
                account.setCreatedAt(LocalDateTime.now());
                account.setUpdatedAt(LocalDateTime.now());
                return account;
            });

            // When
            LimitResponse response = limitService.initializeLimit(testRequest);

            // Then
            assertNotNull(response);
            assertEquals(1L, response.getUserId());
            assertEquals(LimitType.CREDIT, response.getLimitType());
            assertEquals(1000.0, response.getTotalLimit());
            assertEquals(0.0, response.getUsedLimit());
            assertEquals(1000.0, response.getAvailableLimit());
            verify(limitAccountRepository).save(any(LimitAccount.class));
        }

        @Test
        @DisplayName("Should throw exception when limit already exists")
        void initializeLimit_DuplicateLimit() {
            // Given
            when(limitAccountRepository.existsByUserIdAndLimitType(1L, LimitType.CREDIT)).thenReturn(true);

            // When & Then
            assertThrows(DuplicateLimitException.class, () -> limitService.initializeLimit(testRequest));
            verify(limitAccountRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw exception on concurrent insert")
        void initializeLimit_ConcurrentInsert() {
            // Given
            when(limitAccountRepository.existsByUserIdAndLimitType(1L, LimitType.CREDIT)).thenReturn(false);
            when(limitAccountRepository.save(any(LimitAccount.class)))
                    .thenThrow(new DataIntegrityViolationException("Duplicate entry"));

            // When & Then
            assertThrows(DuplicateLimitException.class, () -> limitService.initializeLimit(testRequest));
        }
    }

    @Nested
    @DisplayName("Increase Limit Tests")
    class IncreaseLimitTests {

        @Test
        @DisplayName("Should increase limit successfully")
        void increaseLimit_Success() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));
            when(limitAccountRepository.save(any(LimitAccount.class))).thenReturn(testAccount);

            // When
            LimitResponse response = limitService.increaseLimit(testRequest);

            // Then
            assertNotNull(response);
            assertEquals(11000.0, testAccount.getTotalLimit());
            assertEquals(9000.0, testAccount.getAvailableLimit());
            verify(limitAccountRepository).save(testAccount);
        }

        @Test
        @DisplayName("Should throw exception when limit not found")
        void increaseLimit_NotFound() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.empty());

            // When & Then
            assertThrows(LimitNotFoundException.class, () -> limitService.increaseLimit(testRequest));
        }
    }

    @Nested
    @DisplayName("Decrease Limit Tests")
    class DecreaseLimitTests {

        @Test
        @DisplayName("Should decrease limit successfully")
        void decreaseLimit_Success() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));
            when(limitAccountRepository.save(any(LimitAccount.class))).thenReturn(testAccount);

            // When
            LimitResponse response = limitService.decreaseLimit(testRequest);

            // Then
            assertNotNull(response);
            assertEquals(9000.0, testAccount.getTotalLimit());
            assertEquals(7000.0, testAccount.getAvailableLimit());
            verify(limitAccountRepository).save(testAccount);
        }

        @Test
        @DisplayName("Should throw exception when decrease amount exceeds available limit")
        void decreaseLimit_InsufficientAvailable() {
            // Given
            testRequest.setAmount(9000.0); // More than available (8000)
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));

            // When & Then
            assertThrows(InsufficientLimitException.class, () -> limitService.decreaseLimit(testRequest));
        }
    }

    @Nested
    @DisplayName("Occupy Limit Tests")
    class OccupyLimitTests {

        @Test
        @DisplayName("Should occupy limit successfully")
        void occupyLimit_Success() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));
            when(limitAccountRepository.save(any(LimitAccount.class))).thenReturn(testAccount);

            // When
            LimitResponse response = limitService.occupyLimit(testRequest);

            // Then
            assertNotNull(response);
            assertEquals(3000.0, testAccount.getUsedLimit());
            assertEquals(7000.0, testAccount.getAvailableLimit());
            verify(limitAccountRepository).save(testAccount);
        }

        @Test
        @DisplayName("Should throw exception when occupy amount exceeds available limit")
        void occupyLimit_InsufficientAvailable() {
            // Given
            testRequest.setAmount(9000.0); // More than available (8000)
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));

            // When & Then
            assertThrows(InsufficientLimitException.class, () -> limitService.occupyLimit(testRequest));
        }
    }

    @Nested
    @DisplayName("Release Limit Tests")
    class ReleaseLimitTests {

        @Test
        @DisplayName("Should release limit successfully")
        void releaseLimit_Success() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));
            when(limitAccountRepository.save(any(LimitAccount.class))).thenReturn(testAccount);

            // When
            LimitResponse response = limitService.releaseLimit(testRequest);

            // Then
            assertNotNull(response);
            assertEquals(1000.0, testAccount.getUsedLimit());
            assertEquals(9000.0, testAccount.getAvailableLimit());
            verify(limitAccountRepository).save(testAccount);
        }

        @Test
        @DisplayName("Should throw exception when release amount exceeds used limit")
        void releaseLimit_ExceedsUsed() {
            // Given
            testRequest.setAmount(3000.0); // More than used (2000)
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));

            // When & Then
            assertThrows(InvalidOperationException.class, () -> limitService.releaseLimit(testRequest));
        }
    }

    @Nested
    @DisplayName("Query Limit Tests")
    class QueryLimitTests {

        @Test
        @DisplayName("Should query limit successfully")
        void queryLimit_Success() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.of(testAccount));

            // When
            LimitResponse response = limitService.queryLimit(1L, LimitType.CREDIT);

            // Then
            assertNotNull(response);
            assertEquals(1L, response.getUserId());
            assertEquals(LimitType.CREDIT, response.getLimitType());
            assertEquals(10000.0, response.getTotalLimit());
        }

        @Test
        @DisplayName("Should throw exception when limit not found")
        void queryLimit_NotFound() {
            // Given
            when(limitAccountRepository.findByUserIdAndLimitType(1L, LimitType.CREDIT))
                    .thenReturn(Optional.empty());

            // When & Then
            assertThrows(LimitNotFoundException.class, () -> limitService.queryLimit(1L, LimitType.CREDIT));
        }

        @Test
        @DisplayName("Should query all limits for user successfully")
        void queryAllLimits_Success() {
            // Given
            LimitAccount account2 = LimitAccount.builder()
                    .id(2L)
                    .userId(1L)
                    .limitType(LimitType.LOAN)
                    .totalLimit(50000.0)
                    .usedLimit(10000.0)
                    .availableLimit(40000.0)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            when(limitAccountRepository.findByUserId(1L))
                    .thenReturn(Arrays.asList(testAccount, account2));

            // When
            List<LimitResponse> responses = limitService.queryAllLimits(1L);

            // Then
            assertNotNull(responses);
            assertEquals(2, responses.size());
        }
    }
}
