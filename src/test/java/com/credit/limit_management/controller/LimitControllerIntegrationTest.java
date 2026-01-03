package com.credit.limit_management.controller;

import com.credit.limit_management.dto.LimitRequest;
import com.credit.limit_management.entity.LimitType;
import com.credit.limit_management.repository.LimitAccountRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for LimitController.
 * Tests all API endpoints with real database interactions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LimitControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LimitAccountRepository limitAccountRepository;

    private static final Long TEST_USER_ID = 100L;
    private static final LimitType TEST_LIMIT_TYPE = LimitType.CREDIT;

    @BeforeEach
    void setUp() {
        // Clean up all test data before each test
        limitAccountRepository.deleteAll();
    }

    @AfterAll
    void tearDown() {
        // Clean up after all tests
        limitAccountRepository.deleteAll();
    }

    @Test
    @Order(1)
    @DisplayName("POST /api/limits/init - Should initialize limit successfully")
    void initializeLimit_Success() throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(10000.0)
                .build();

        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(TEST_USER_ID))
                .andExpect(jsonPath("$.data.limitType").value(TEST_LIMIT_TYPE.name()))
                .andExpect(jsonPath("$.data.totalLimit").value(10000.0))
                .andExpect(jsonPath("$.data.usedLimit").value(0.0))
                .andExpect(jsonPath("$.data.availableLimit").value(10000.0));
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/limits/init - Should return conflict for duplicate limit")
    void initializeLimit_Duplicate() throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(10000.0)
                .build();

        // First create
        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Try duplicate
        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(3)
    @DisplayName("PUT /api/limits/increase - Should increase limit successfully")
    void increaseLimit_Success() throws Exception {
        initializeTestLimit(10000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(5000.0)
                .build();

        mockMvc.perform(put("/api/limits/increase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalLimit").value(15000.0))
                .andExpect(jsonPath("$.data.availableLimit").value(15000.0));
    }

    @Test
    @Order(4)
    @DisplayName("PUT /api/limits/decrease - Should decrease limit successfully")
    void decreaseLimit_Success() throws Exception {
        initializeTestLimit(10000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(3000.0)
                .build();

        mockMvc.perform(put("/api/limits/decrease")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalLimit").value(7000.0))
                .andExpect(jsonPath("$.data.availableLimit").value(7000.0));
    }

    @Test
    @Order(5)
    @DisplayName("PUT /api/limits/decrease - Should return bad request for insufficient limit")
    void decreaseLimit_Insufficient() throws Exception {
        initializeTestLimit(10000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(15000.0)
                .build();

        mockMvc.perform(put("/api/limits/decrease")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(6)
    @DisplayName("POST /api/limits/occupy - Should occupy limit successfully")
    void occupyLimit_Success() throws Exception {
        initializeTestLimit(10000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(3000.0)
                .build();

        mockMvc.perform(post("/api/limits/occupy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.usedLimit").value(3000.0))
                .andExpect(jsonPath("$.data.availableLimit").value(7000.0));
    }

    @Test
    @Order(7)
    @DisplayName("POST /api/limits/occupy - Should return bad request for insufficient available")
    void occupyLimit_Insufficient() throws Exception {
        initializeTestLimit(10000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(15000.0)
                .build();

        mockMvc.perform(post("/api/limits/occupy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(8)
    @DisplayName("POST /api/limits/release - Should release limit successfully")
    void releaseLimit_Success() throws Exception {
        initializeTestLimit(10000.0);
        occupyTestLimit(5000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(2000.0)
                .build();

        mockMvc.perform(post("/api/limits/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.usedLimit").value(3000.0))
                .andExpect(jsonPath("$.data.availableLimit").value(7000.0));
    }

    @Test
    @Order(9)
    @DisplayName("POST /api/limits/release - Should return bad request for releasing more than used")
    void releaseLimit_ExceedsUsed() throws Exception {
        initializeTestLimit(10000.0);
        occupyTestLimit(2000.0);

        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(5000.0)
                .build();

        mockMvc.perform(post("/api/limits/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(10)
    @DisplayName("GET /api/limits/{userId}/{limitType} - Should query limit successfully")
    void queryLimit_Success() throws Exception {
        initializeTestLimit(10000.0);

        mockMvc.perform(get("/api/limits/{userId}/{limitType}", TEST_USER_ID, TEST_LIMIT_TYPE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(TEST_USER_ID))
                .andExpect(jsonPath("$.data.limitType").value(TEST_LIMIT_TYPE.name()));
    }

    @Test
    @Order(11)
    @DisplayName("GET /api/limits/{userId}/{limitType} - Should return not found")
    void queryLimit_NotFound() throws Exception {
        mockMvc.perform(get("/api/limits/{userId}/{limitType}", 999L, LimitType.LOAN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(12)
    @DisplayName("GET /api/limits/{userId} - Should query all limits successfully")
    void queryAllLimits_Success() throws Exception {
        initializeTestLimit(10000.0);

        mockMvc.perform(get("/api/limits/{userId}", TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @Order(13)
    @DisplayName("POST /api/limits/init - Should return bad request for invalid input")
    void initializeLimit_InvalidInput() throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(null)
                .limitType(TEST_LIMIT_TYPE)
                .amount(10000.0)
                .build();

        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(14)
    @DisplayName("POST /api/limits/init - Should return bad request for negative amount")
    void initializeLimit_NegativeAmount() throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(-100.0)
                .build();

        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private void initializeTestLimit(Double amount) throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(amount)
                .build();

        mockMvc.perform(post("/api/limits/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private void occupyTestLimit(Double amount) throws Exception {
        LimitRequest request = LimitRequest.builder()
                .userId(TEST_USER_ID)
                .limitType(TEST_LIMIT_TYPE)
                .amount(amount)
                .build();

        mockMvc.perform(post("/api/limits/occupy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
