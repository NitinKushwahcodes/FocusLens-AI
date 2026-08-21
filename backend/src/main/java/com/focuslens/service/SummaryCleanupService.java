package com.focuslens.service;

import com.focuslens.repository.DailySummaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class SummaryCleanupService {

    private static final Logger logger = LoggerFactory.getLogger(SummaryCleanupService.class);

    private final DailySummaryRepository dailySummaryRepository;

    public SummaryCleanupService(DailySummaryRepository dailySummaryRepository) {
        this.dailySummaryRepository = dailySummaryRepository;
    }

    /**
     * Deletes all daily summary rollups older than 15 days.
     * Runs daily at 3:30 AM server time (staggered after screenshot cleanup).
     * Activity logs remain untouched.
     */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public int deleteExpiredSummaries() {
        Instant cutoff = Instant.now().minus(15, ChronoUnit.DAYS);
        return deleteExpiredSummariesBefore(cutoff);
    }

    /**
     * Explicit cutoff helper for scheduled execution and unit tests.
     */
    @Transactional
    public int deleteExpiredSummariesBefore(Instant cutoff) {
        int count = dailySummaryRepository.deleteByCycleStartAtBefore(cutoff);
        logger.info("Daily summary cleanup: deleted {} expired summaries", count);
        return count;
    }
}
