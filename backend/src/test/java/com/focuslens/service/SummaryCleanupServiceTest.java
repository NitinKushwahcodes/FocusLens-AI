package com.focuslens.service;

import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.DailySummary;
import com.focuslens.entity.User;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.DailySummaryRepository;
import com.focuslens.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class SummaryCleanupServiceTest {

    @Autowired
    private SummaryCleanupService summaryCleanupService;

    @Autowired
    private DailySummaryRepository dailySummaryRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        activityLogRepository.deleteAll();
        dailySummaryRepository.deleteAll();
        userRepository.deleteAll();

        testUser = userRepository.save(new User("summaryUser", "summary@test.com", "hash123"));
    }

    @Test
    @DisplayName("Deletes summaries older than 15 days while preserving recent summaries and all activity_logs/users")
    void testDeleteExpiredSummaries() {
        Instant now = Instant.now();
        Instant oldCycleStart = now.minus(20, ChronoUnit.DAYS); // > 15 days old
        Instant recentCycleStart = now.minus(5, ChronoUnit.DAYS); // < 15 days old

        // Create expired daily summary
        DailySummary oldSummary = new DailySummary();
        oldSummary.setUser(testUser);
        oldSummary.setCycleStartAt(oldCycleStart);
        oldSummary.setCycleEndAt(oldCycleStart.plusSeconds(86400));
        oldSummary.setProductivityAvg(75);
        oldSummary.setTotalActiveMinutes(120);
        oldSummary.setIsComplete(true);
        oldSummary = dailySummaryRepository.save(oldSummary);

        // Create recent daily summary
        DailySummary recentSummary = new DailySummary();
        recentSummary.setUser(testUser);
        recentSummary.setCycleStartAt(recentCycleStart);
        recentSummary.setCycleEndAt(recentCycleStart.plusSeconds(86400));
        recentSummary.setProductivityAvg(85);
        recentSummary.setTotalActiveMinutes(240);
        recentSummary.setIsComplete(true);
        recentSummary = dailySummaryRepository.save(recentSummary);

        // Create activity logs for both periods
        ActivityLog oldLog = new ActivityLog();
        oldLog.setUser(testUser);
        oldLog.setUrl("https://oldwork.com");
        oldLog.setDomain("oldwork.com");
        oldLog.setCategory(Category.WORK);
        oldLog.setProductivityScore(75);
        oldLog.setRecordedAt(oldCycleStart.plusSeconds(600));
        oldLog.setCycleStartAt(oldCycleStart);
        activityLogRepository.save(oldLog);

        ActivityLog recentLog = new ActivityLog();
        recentLog.setUser(testUser);
        recentLog.setUrl("https://recentwork.com");
        recentLog.setDomain("recentwork.com");
        recentLog.setCategory(Category.CODING);
        recentLog.setProductivityScore(90);
        recentLog.setRecordedAt(recentCycleStart.plusSeconds(600));
        recentLog.setCycleStartAt(recentCycleStart);
        activityLogRepository.save(recentLog);

        assertEquals(2, dailySummaryRepository.count());
        assertEquals(2, activityLogRepository.count());
        assertEquals(1, userRepository.count());

        // Run cleanup with cutoff at 15 days ago
        Instant cutoff = now.minus(15, ChronoUnit.DAYS);
        int deletedCount = summaryCleanupService.deleteExpiredSummariesBefore(cutoff);

        assertEquals(1, deletedCount);

        // Assert only recent summary remains
        assertEquals(1, dailySummaryRepository.count());
        assertFalse(dailySummaryRepository.existsById(oldSummary.getId()));
        assertTrue(dailySummaryRepository.existsById(recentSummary.getId()));

        // Assert all activity_logs remain completely untouched in count and data
        assertEquals(2, activityLogRepository.count());
        assertTrue(activityLogRepository.existsById(oldLog.getId()));
        assertTrue(activityLogRepository.existsById(recentLog.getId()));

        // Assert users table is completely unaffected
        assertEquals(1, userRepository.count());
    }
}
