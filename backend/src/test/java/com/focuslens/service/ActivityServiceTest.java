package com.focuslens.service;

import com.focuslens.dto.ActivityLogResponse;
import com.focuslens.dto.CaptureRequest;
import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.ScoreSource;
import com.focuslens.entity.User;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.ScreenshotRepository;
import com.focuslens.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityLogRepository activityLogRepository;

    @Mock
    private ScreenshotRepository screenshotRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GeminiVisionService geminiVisionService;

    @Mock
    private SignalCombiner signalCombiner;

    @Mock
    private ScoreCalculator scoreCalculator;

    @Mock
    private DailyCycleService dailyCycleService;

    @Mock
    private SummaryService summaryService;

    @InjectMocks
    private ActivityService activityService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("nitin", "nitin@test.com", "hash");
        testUser.setId(1L);
    }

    @Test
    @DisplayName("First capture initializes tracking_started_at on User")
    void testCaptureInitializesTrackingStartedAt() {
        assertNull(testUser.getTrackingStartedAt());

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Instant now = Instant.parse("2026-08-21T10:00:00Z");
        DailyCycleService.CycleBounds bounds = new DailyCycleService.CycleBounds(now, now.plusSeconds(86400), false);
        when(dailyCycleService.getCurrentCycle(any(User.class), any(Instant.class))).thenReturn(bounds);

        GeminiSignalResult mockSignals = new GeminiSignalResult(
                "Reading MDN Docs", Category.CODING, true, false, 90, Collections.singletonList("docs")
        );
        when(geminiVisionService.analyzeScreenshot(any(), anyString(), anyString())).thenReturn(mockSignals);

        when(signalCombiner.combine(any(), anyString())).thenReturn(
                new SignalCombiner.SignalCombinationResult(Category.CODING, false, "PASSTHROUGH")
        );

        when(scoreCalculator.calculateScore(anyString(), eq(Category.CODING))).thenReturn(
                new ScoreCalculator.ScoreResult(95, ScoreSource.DOMAIN_OVERRIDE)
        );

        when(activityLogRepository.save(any(ActivityLog.class))).thenAnswer(invocation -> {
            ActivityLog log = invocation.getArgument(0);
            log.setId(101L);
            return log;
        });

        CaptureRequest request = new CaptureRequest(null, "https://developer.mozilla.org", "MDN", now.toString());
        ActivityLogResponse response = activityService.captureActivity(testUser, request);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals(Category.CODING, response.getCategory());
        assertEquals(95, response.getProductivityScore());
        assertEquals(ScoreSource.DOMAIN_OVERRIDE, response.getScoreSource());
        assertNotNull(testUser.getTrackingStartedAt());
        verify(userRepository, times(1)).save(testUser);
        verify(summaryService, times(1)).updateCurrentCycleSummary(eq(testUser), any(Instant.class));
    }
}
