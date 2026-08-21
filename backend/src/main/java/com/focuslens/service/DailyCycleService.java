package com.focuslens.service;

import com.focuslens.entity.User;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class DailyCycleService {

    public static final Duration CYCLE_DURATION = Duration.ofHours(24);

    public static class CycleBounds {
        private final Instant cycleStartAt;
        private final Instant cycleEndAt;
        private final boolean isComplete;

        public CycleBounds(Instant cycleStartAt, Instant cycleEndAt, boolean isComplete) {
            this.cycleStartAt = cycleStartAt;
            this.cycleEndAt = cycleEndAt;
            this.isComplete = isComplete;
        }

        public Instant getCycleStartAt() {
            return cycleStartAt;
        }

        public Instant getCycleEndAt() {
            return cycleEndAt;
        }

        public boolean isComplete() {
            return isComplete;
        }
    }

    public CycleBounds calculateCycleBounds(Instant trackingStartedAt, Instant referenceTime) {
        Instant now = referenceTime != null ? referenceTime : Instant.now();

        if (trackingStartedAt == null) {
            Instant end = now.plus(CYCLE_DURATION);
            return new CycleBounds(now, end, false);
        }

        if (now.isBefore(trackingStartedAt)) {
            Instant end = trackingStartedAt.plus(CYCLE_DURATION);
            return new CycleBounds(trackingStartedAt, end, false);
        }

        long elapsedMillis = Duration.between(trackingStartedAt, now).toMillis();
        long cycleMillis = CYCLE_DURATION.toMillis();
        long cyclesCompleted = elapsedMillis / cycleMillis;

        Instant cycleStart = trackingStartedAt.plusMillis(cyclesCompleted * cycleMillis);
        Instant cycleEnd = cycleStart.plusMillis(cycleMillis);
        boolean isComplete = !now.isBefore(cycleEnd);

        return new CycleBounds(cycleStart, cycleEnd, isComplete);
    }

    public CycleBounds getCurrentCycle(User user) {
        return getCurrentCycle(user, Instant.now());
    }

    public CycleBounds getCurrentCycle(User user, Instant now) {
        if (user == null || user.getTrackingStartedAt() == null) {
            Instant current = now != null ? now : Instant.now();
            return new CycleBounds(current, current.plus(CYCLE_DURATION), false);
        }
        return calculateCycleBounds(user.getTrackingStartedAt(), now);
    }

    public Instant getCurrentCycleStart(User user) {
        return getCurrentCycle(user).getCycleStartAt();
    }

    public Instant getCurrentCycleEnd(User user) {
        return getCurrentCycle(user).getCycleEndAt();
    }
}
