package com.focuslens.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.focuslens.dto.CaptureRequest;
import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.Category;
import com.focuslens.entity.User;
import com.focuslens.repository.UserRepository;
import com.focuslens.security.JwtUtil;
import com.focuslens.service.GeminiVisionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ActivityControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GeminiVisionService geminiVisionService;

    private User testUser;
    private String bearerToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        testUser = new User("integration_user", "integration@test.com", "$2a$10$dummyHashPass12345678901234567890");
        testUser = userRepository.save(testUser);
        bearerToken = jwtUtil.generateExtensionToken(testUser.getId(), testUser.getEmail());
    }

    @Test
    @DisplayName("POST /api/activity/capture with Bearer token creates activity log and returns 201 with signals")
    void testCaptureActivityIntegration() throws Exception {
        GeminiSignalResult mockSignals = new GeminiSignalResult(
                "Reading developer documentation",
                Category.CODING,
                true,
                false,
                88,
                Arrays.asList("react", "docs")
        );
        when(geminiVisionService.analyzeScreenshot(any(), anyString(), anyString())).thenReturn(mockSignals);

        CaptureRequest request = new CaptureRequest(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
                "https://react.dev",
                "React Documentation",
                "2026-08-21T12:00:00Z"
        );

        mockMvc.perform(post("/api/activity/capture")
                        .header("Authorization", "Bearer " + bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.category").value("CODING"))
                .andExpect(jsonPath("$.productivityScore").exists())
                .andExpect(jsonPath("$.isFocusedWork").value(true))
                .andExpect(jsonPath("$.isPassiveConsumption").value(false))
                .andExpect(jsonPath("$.aiConfidence").value(88));
    }

    @Test
    @DisplayName("GET /api/activity/summary/current returns open cycle metrics")
    void testGetCurrentSummaryIntegration() throws Exception {
        mockMvc.perform(get("/api/activity/summary/current")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cycleStartAt").exists())
                .andExpect(jsonPath("$.cycleEndAt").exists())
                .andExpect(jsonPath("$.isComplete").value(false));
    }
}
