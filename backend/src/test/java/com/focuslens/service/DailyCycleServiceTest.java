package com.focuslens.service;

import com.focuslens.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DailyCycleServiceTest {

    private DailyCycleService dailyCycleService;

    @BeforeEach
    void setUp() {
        dailyCycleService = new DailyCycleService();
    }

    @Test
    @DisplayName("5 hours elapsed: stays in first 24h cycle (Aug 20 11:00 PM -> Aug 21 11:00 PM)")
    void testCycleBounds_5HoursElapsed() {
        // Install at Aug 20, 23:00 UTC
        Instant installTime = Instant.parse("2026-08-20T23:00:00Z");
        // Reference time: Aug 21, 04:00 UTC (5 hours elapsed)
        Instant refTime = Instant.parse("2026-08-21T04:00:00Z");

        DailyCycleService.CycleBounds bounds = dailyCycleService.calculateCycleBounds(installTime, refTime);

        assertEquals(installTime, bounds.getCycleStartAt());
        assertEquals(installTime.plus(Duration.ofHours(24)), bounds.getCycleEndAt());
        assertFalse(bounds.isComplete());
    }

    @Test
    @DisplayName("27 hours elapsed: advances to second 24h cycle (Aug 21 11:00 PM -> Aug 22 11:00 PM)")
    void testCycleBounds_27HoursElapsed() {
        Instant installTime = Instant.parse("2026-08-20T23:00:00Z");
        // Reference time: Aug 22, 02:00 UTC (27 hours elapsed = 1 cycle + 3h)
        Instant refTime = Instant.parse("2026-08-22T02:00:00Z");

        DailyCycleService.CycleBounds bounds = dailyCycleService.calculateCycleBounds(installTime, refTime);

        Instant expectedStart = installTime.plus(Duration.ofHours(24));
        Instant expectedEnd = expectedStart.plus(Duration.ofHours(24));

        assertEquals(expectedStart, bounds.getCycleStartAt());
        assertEquals(expectedEnd, bounds.getCycleEndAt());
        assertFalse(bounds.isComplete());
    }

    @Test
    @DisplayName("Exactly 24 hours elapsed: rolls to next cycle (cyclesCompleted = 1)")
    void testCycleBounds_Exact24HoursBoundary() {
        Instant installTime = Instant.parse("2026-08-20T23:00:00Z");
        // Reference time: exactly 24 hours later
        Instant refTime = installTime.plus(Duration.ofHours(24));

        DailyCycleService.CycleBounds bounds = dailyCycleService.calculateCycleBounds(installTime, refTime);

        Instant expectedStart = installTime.plus(Duration.ofHours(24));
        assertEquals(expectedStart, bounds.getCycleStartAt());
        assertEquals(expectedStart.plus(Duration.ofHours(24)), bounds.getCycleEndAt());
    }

    @Test
    @DisplayName("Null trackingStartedAt generates immediate 24h window")
    void testCycleBounds_NullTrackingStartedAt() {
        User user = new User("test", "test@test.com", "hash");
        assertNull(user.getTrackingStartedAt());

        Instant now = Instant.parse("2026-08-21T12:00:00Z");
        DailyCycleService.CycleBounds bounds = dailyCycleService.getCurrentCycle(user, now);

        assertEquals(now, bounds.getCycleStartAt());
        assertEquals(now.plus(Duration.ofHours(24)), bounds.getCycleEndAt());
    }
}
