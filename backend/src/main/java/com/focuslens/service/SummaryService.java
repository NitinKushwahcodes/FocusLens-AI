package com.focuslens.service;

import com.focuslens.dto.CategoryStat;
import com.focuslens.dto.DailySummaryResponse;
import com.focuslens.dto.DomainStat;
import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.DailySummary;
import com.focuslens.entity.User;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.DailySummaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@EnableScheduling
public class SummaryService {

    private static final Logger logger = LoggerFactory.getLogger(SummaryService.class);

    private final DailySummaryRepository dailySummaryRepository;
    private final ActivityLogRepository activityLogRepository;
    private final DailyCycleService dailyCycleService;

    public SummaryService(DailySummaryRepository dailySummaryRepository,
                          ActivityLogRepository activityLogRepository,
                          DailyCycleService dailyCycleService) {
        this.dailySummaryRepository = dailySummaryRepository;
        this.activityLogRepository = activityLogRepository;
        this.dailyCycleService = dailyCycleService;
    }

    @Transactional
    public DailySummary updateCurrentCycleSummary(User user, Instant cycleStartAt) {
        DailyCycleService.CycleBounds bounds = dailyCycleService.calculateCycleBounds(
                user.getTrackingStartedAt(),
                cycleStartAt
        );

        List<ActivityLog> logs = activityLogRepository.findByUserAndCycleStartAtOrderByRecordedAtAsc(user, bounds.getCycleStartAt());

        DailySummary summary = dailySummaryRepository.findByUserAndCycleStartAt(user, bounds.getCycleStartAt())
                .orElseGet(() -> {
                    DailySummary ds = new DailySummary();
                    ds.setUser(user);
                    ds.setCycleStartAt(bounds.getCycleStartAt());
                    ds.setCycleEndAt(bounds.getCycleEndAt());
                    ds.setIsComplete(false);
                    return ds;
                });

        if (logs.isEmpty()) {
            summary.setTotalActiveMinutes(0);
            summary.setProductivityAvg(0);
            summary.setTopDomain("None");
            summary.setTopCategory("None");
            summary.setCategoryBreakdown(new HashMap<>());
            summary.setDomainBreakdown(new HashMap<>());
            summary.setAiDailySummary("No activity logged for this cycle yet.");
            return dailySummaryRepository.save(summary);
        }

        // Calculate total seconds and active minutes
        int totalSeconds = 0;
        int scoreSum = 0;
        Map<String, Integer> categoryDurationSec = new HashMap<>();
        Map<String, Integer> domainDurationSec = new HashMap<>();

        for (ActivityLog log : logs) {
            int duration = log.getDurationSeconds() != null && log.getDurationSeconds() > 0 ? log.getDurationSeconds() : 20;
            totalSeconds += duration;
            scoreSum += (log.getProductivityScore() != null ? log.getProductivityScore() : 50);

            String catName = log.getCategory() != null ? log.getCategory().name() : Category.OTHER.name();
            categoryDurationSec.put(catName, categoryDurationSec.getOrDefault(catName, 0) + duration);

            String domain = log.getDomain() != null && !log.getDomain().isEmpty() ? log.getDomain() : "unknown";
            domainDurationSec.put(domain, domainDurationSec.getOrDefault(domain, 0) + duration);
        }

        int activeMinutes = Math.max(1, totalSeconds / 60);
        int productivityAvg = Math.round((float) scoreSum / logs.size());

        // Top Category
        String topCategory = categoryDurationSec.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("OTHER");

        // Top Domain
        String topDomain = domainDurationSec.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("unknown");

        // Convert duration breakdowns to minutes (minimum 1 min per entry)
        Map<String, Object> categoryBreakdown = new HashMap<>();
        categoryDurationSec.forEach((k, v) -> categoryBreakdown.put(k, Math.max(1, v / 60)));

        Map<String, Object> domainBreakdown = new HashMap<>();
        domainDurationSec.forEach((k, v) -> domainBreakdown.put(k, Math.max(1, v / 60)));

        // Generate synthetic readable AI summary
        String generatedSummary = buildDailySummaryText(topCategory, topDomain, activeMinutes, productivityAvg, logs.size());

        summary.setTotalActiveMinutes(activeMinutes);
        summary.setProductivityAvg(productivityAvg);
        summary.setTopCategory(topCategory);
        summary.setTopDomain(topDomain);
        summary.setCategoryBreakdown(categoryBreakdown);
        summary.setDomainBreakdown(domainBreakdown);
        summary.setAiDailySummary(generatedSummary);
        summary.setIsComplete(Instant.now().isAfter(bounds.getCycleEndAt()));

        return dailySummaryRepository.save(summary);
    }

    @Transactional(readOnly = true)
    public DailySummaryResponse getCurrentSummary(User user) {
        DailyCycleService.CycleBounds bounds = dailyCycleService.getCurrentCycle(user);
        Optional<DailySummary> summaryOpt = dailySummaryRepository.findByUserAndCycleStartAt(user, bounds.getCycleStartAt());

        if (summaryOpt.isPresent()) {
            return toResponse(summaryOpt.get());
        }

        // Return initialized empty response for current open cycle
        DailySummaryResponse empty = new DailySummaryResponse();
        empty.setCycleStartAt(bounds.getCycleStartAt());
        empty.setCycleEndAt(bounds.getCycleEndAt());
        empty.setIsComplete(bounds.isComplete());
        empty.setTotalActiveMinutes(0);
        empty.setProductivityAvg(0);
        empty.setTopDomain("None");
        empty.setTopCategory("None");
        empty.setCategoryBreakdown(new HashMap<>());
        empty.setDomainBreakdown(new HashMap<>());
        empty.setAiDailySummary("Cycle in progress. No activity recorded yet.");
        return empty;
    }

    @Transactional(readOnly = true)
    public List<DailySummaryResponse> getSummaryHistory(User user, int limit) {
        int effectiveLimit = Math.max(1, Math.min(30, limit));
        List<DailySummary> list = dailySummaryRepository.findAllByUserOrderByCycleStartAtDesc(
                user,
                PageRequest.of(0, effectiveLimit)
        );
        return list.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DomainStat> getDomainStats(User user, int days) {
        Instant since = Instant.now().minus(Duration.ofDays(Math.max(1, days)));
        List<Object[]> rawStats = activityLogRepository.findDomainStatsSince(user, since);
        List<DomainStat> results = new ArrayList<>();

        for (Object[] row : rawStats) {
            String domain = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            Long totalSec = row[2] != null ? ((Number) row[2]).longValue() : count * 20;
            int minutes = Math.max(1, (int) (totalSec / 60));
            results.add(new DomainStat(domain, count, minutes));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<CategoryStat> getCategoryStats(User user, int days) {
        Instant since = Instant.now().minus(Duration.ofDays(Math.max(1, days)));
        List<Object[]> rawStats = activityLogRepository.findCategoryStatsSince(user, since);
        List<CategoryStat> results = new ArrayList<>();

        for (Object[] row : rawStats) {
            Category category = (Category) row[0];
            Long count = ((Number) row[1]).longValue();
            Long totalSec = row[2] != null ? ((Number) row[2]).longValue() : count * 20;
            int minutes = Math.max(1, (int) (totalSec / 60));
            results.add(new CategoryStat(category, count, minutes));
        }
        return results;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void sweepCompletedCycles() {
        Instant now = Instant.now();
        List<DailySummary> expiredIncomplete = dailySummaryRepository.findByIsCompleteFalseAndCycleEndAtLessThanEqual(now);
        for (DailySummary ds : expiredIncomplete) {
            ds.setIsComplete(true);
            dailySummaryRepository.save(ds);
            logger.info("Marked cycle completed for user {} [{} - {}]", ds.getUser().getId(), ds.getCycleStartAt(), ds.getCycleEndAt());
        }
    }

    private String buildDailySummaryText(String topCategory, String topDomain, int minutes, int avgScore, int logCount) {
        String level = avgScore >= 75 ? "High focus and high productivity" :
                (avgScore >= 50 ? "Moderate productivity" : "Distracted session with low focus");
        return String.format("%s. Logged %d minutes across %d captures. Main focus was on %s with top activity at %s.",
                level, minutes, logCount, topCategory, topDomain);
    }

    public DailySummaryResponse toResponse(DailySummary summary) {
        DailySummaryResponse resp = new DailySummaryResponse();
        resp.setId(summary.getId());
        resp.setCycleStartAt(summary.getCycleStartAt());
        resp.setCycleEndAt(summary.getCycleEndAt());
        resp.setIsComplete(summary.getIsComplete());
        resp.setTotalActiveMinutes(summary.getTotalActiveMinutes());
        resp.setProductivityAvg(summary.getProductivityAvg());
        resp.setTopDomain(summary.getTopDomain());
        resp.setTopCategory(summary.getTopCategory());
        resp.setCategoryBreakdown(summary.getCategoryBreakdown());
        resp.setDomainBreakdown(summary.getDomainBreakdown());
        resp.setAiDailySummary(summary.getAiDailySummary());
        return resp;
    }
}
