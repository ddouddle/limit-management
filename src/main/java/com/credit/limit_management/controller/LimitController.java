package com.credit.limit_management.controller;

import com.credit.limit_management.dto.ApiResponse;
import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.dto.LimitResponse;
import com.credit.limit_management.entity.LimitType;
import com.credit.limit_management.service.LimitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for limit management operations.
 */
@RestController
@RequestMapping("/api/limits")
@RequiredArgsConstructor
public class LimitController {

    private final LimitService limitService;

    /**
     * Initialize a new limit account for a user.
     */
    @PostMapping("/init")
    public ResponseEntity<ApiResponse<LimitResponse>> initializeLimit(@Valid @RequestBody LimitRequest request) {
        LimitResponse response = limitService.initializeLimit(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Limit initialized successfully", response));
    }

    /**
     * Increase the total limit for a user's limit account.
     */
    @PutMapping("/increase")
    public ResponseEntity<ApiResponse<LimitResponse>> increaseLimit(@Valid @RequestBody LimitRequest request) {
        LimitResponse response = limitService.increaseLimit(request);
        return ResponseEntity.ok(ApiResponse.success("Limit increased successfully", response));
    }

    /**
     * Decrease the total limit for a user's limit account.
     */
    @PutMapping("/decrease")
    public ResponseEntity<ApiResponse<LimitResponse>> decreaseLimit(@Valid @RequestBody LimitRequest request) {
        LimitResponse response = limitService.decreaseLimit(request);
        return ResponseEntity.ok(ApiResponse.success("Limit decreased successfully", response));
    }

    /**
     * Occupy (use) a portion of the available limit.
     */
    @PostMapping("/occupy")
    public ResponseEntity<ApiResponse<LimitResponse>> occupyLimit(@Valid @RequestBody LimitRequest request) {
        LimitResponse response = limitService.occupyLimit(request);
        return ResponseEntity.ok(ApiResponse.success("Limit occupied successfully", response));
    }

    /**
     * Release (restore) a portion of the used limit.
     */
    @PostMapping("/release")
    public ResponseEntity<ApiResponse<LimitResponse>> releaseLimit(@Valid @RequestBody LimitRequest request) {
        LimitResponse response = limitService.releaseLimit(request);
        return ResponseEntity.ok(ApiResponse.success("Limit released successfully", response));
    }

    /**
     * Query a specific limit account by user ID and limit type.
     */
    @GetMapping("/{userId}/{limitType}")
    public ResponseEntity<ApiResponse<LimitResponse>> queryLimit(
            @PathVariable Long userId,
            @PathVariable LimitType limitType) {
        LimitResponse response = limitService.queryLimit(userId, limitType);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Query all limit accounts for a user.
     */
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<List<LimitResponse>>> queryAllLimits(@PathVariable Long userId) {
        List<LimitResponse> response = limitService.queryAllLimits(userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
