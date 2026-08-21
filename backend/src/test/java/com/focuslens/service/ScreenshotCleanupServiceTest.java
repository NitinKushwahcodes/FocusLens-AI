package com.focuslens.service;

import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.Screenshot;
import com.focuslens.entity.User;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.ScreenshotRepository;
import com.focuslens.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class ScreenshotCleanupServiceTest {

    @Autowired
    private ScreenshotCleanupService screenshotCleanupService;

    @Autowired
    private ScreenshotRepository screenshotRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        activityLogRepository.deleteAll();
        screenshotRepository.deleteAll();
        userRepository.deleteAll();

        testUser = userRepository.save(new User("cleanupUser", "cleanup@test.com", "hash123"));
    }

    @Test
    @DisplayName("Deletes screenshots older than 48h while preserving recent screenshots and all activity_logs/users")
    void testDeleteExpiredScreenshots() {
        Instant now = Instant.now();
        Instant oldTime = now.minus(50, ChronoUnit.HOURS); // > 48h old
        Instant recentTime = now.minus(10, ChronoUnit.HOURS); // < 48h old

        // Create expired screenshot
        Screenshot oldScreenshot = new Screenshot(testUser, "old-image-bytes".getBytes(StandardCharsets.UTF_8), 100, oldTime);
        oldScreenshot = screenshotRepository.save(oldScreenshot);

        // Create recent screenshot
        Screenshot recentScreenshot = new Screenshot(testUser, "recent-image-bytes".getBytes(StandardCharsets.UTF_8), 200, recentTime);
        recentScreenshot = screenshotRepository.save(recentScreenshot);

        // Create activity logs linked to both
        ActivityLog oldLog = new ActivityLog();
        oldLog.setUser(testUser);
        oldLog.setUrl("https://old.com");
        oldLog.setDomain("old.com");
        oldLog.setCategory(Category.CODING);
        oldLog.setProductivityScore(90);
        oldLog.setRecordedAt(oldTime);
        oldLog.setCycleStartAt(oldTime);
        oldLog.setScreenshot(oldScreenshot);
        oldLog = activityLogRepository.save(oldLog);

        ActivityLog recentLog = new ActivityLog();
        recentLog.setUser(testUser);
        recentLog.setUrl("https://recent.com");
        recentLog.setDomain("recent.com");
        recentLog.setCategory(Category.WORK);
        recentLog.setProductivityScore(80);
        recentLog.setRecordedAt(recentTime);
        recentLog.setCycleStartAt(recentTime);
        recentLog.setScreenshot(recentScreenshot);
        recentLog = activityLogRepository.save(recentLog);

        assertEquals(2, screenshotRepository.count());
        assertEquals(2, activityLogRepository.count());
        assertEquals(1, userRepository.count());

        // Run cleanup with cutoff at 48 hours ago
        Instant cutoff = now.minus(48, ChronoUnit.HOURS);
        int deletedCount = screenshotCleanupService.deleteExpiredScreenshotsBefore(cutoff);

        assertEquals(1, deletedCount);

        // Assert only recent screenshot remains
        assertEquals(1, screenshotRepository.count());
        assertFalse(screenshotRepository.existsById(oldScreenshot.getId()));
        assertTrue(screenshotRepository.existsById(recentScreenshot.getId()));

        // Assert all activity_logs remain completely untouched in count
        assertEquals(2, activityLogRepository.count());

        // Assert old log has null screenshot, recent log still points to recent screenshot
        ActivityLog reloadedOldLog = activityLogRepository.findById(oldLog.getId()).orElseThrow();
        assertNull(reloadedOldLog.getScreenshot());

        ActivityLog reloadedRecentLog = activityLogRepository.findById(recentLog.getId()).orElseThrow();
        assertNotNull(reloadedRecentLog.getScreenshot());
        assertEquals(recentScreenshot.getId(), reloadedRecentLog.getScreenshot().getId());

        // Assert users table is completely unaffected
        assertEquals(1, userRepository.count());
    }
}
