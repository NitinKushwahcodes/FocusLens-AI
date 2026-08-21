package com.focuslens.service;

import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.ScreenshotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class ScreenshotCleanupService {

    private static final Logger logger = LoggerFactory.getLogger(ScreenshotCleanupService.class);

    private final ScreenshotRepository screenshotRepository;
    private final ActivityLogRepository activityLogRepository;

    public ScreenshotCleanupService(ScreenshotRepository screenshotRepository,
                                    ActivityLogRepository activityLogRepository) {
        this.screenshotRepository = screenshotRepository;
        this.activityLogRepository = activityLogRepository;
    }

    /**
     * Deletes all screenshots older than 48 hours (2-day rolling window).
     * Runs daily at 3:00 AM server time.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public int deleteExpiredScreenshots() {
        Instant cutoff = Instant.now().minus(48, ChronoUnit.HOURS);
        return deleteExpiredScreenshotsBefore(cutoff);
    }

    /**
     * Explicit cutoff helper for scheduled execution and unit tests.
     */
    @Transactional
    public int deleteExpiredScreenshotsBefore(Instant cutoff) {
        // Explicitly nullify activity_log references to prevent FK constraint violations
        activityLogRepository.nullifyScreenshotReferencesBefore(cutoff);
        int count = screenshotRepository.deleteByCapturedAtBefore(cutoff);
        logger.info("Screenshot cleanup: deleted {} expired screenshots", count);
        return count;
    }
}
