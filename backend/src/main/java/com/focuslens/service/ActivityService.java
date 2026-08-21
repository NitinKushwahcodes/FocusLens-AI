package com.focuslens.service;

import com.focuslens.dto.ActivityLogResponse;
import com.focuslens.dto.CaptureRequest;
import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.dto.PageResponse;
import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.Screenshot;
import com.focuslens.entity.User;
import com.focuslens.exception.ResourceNotFoundException;
import com.focuslens.repository.ActivityLogRepository;
import com.focuslens.repository.ScreenshotRepository;
import com.focuslens.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ActivityService {

    private static final Logger logger = LoggerFactory.getLogger(ActivityService.class);

    private final ActivityLogRepository activityLogRepository;
    private final ScreenshotRepository screenshotRepository;
    private final UserRepository userRepository;
    private final GeminiVisionService geminiVisionService;
    private final SignalCombiner signalCombiner;
    private final ScoreCalculator scoreCalculator;
    private final DailyCycleService dailyCycleService;
    private final SummaryService summaryService;

    public ActivityService(ActivityLogRepository activityLogRepository,
                           ScreenshotRepository screenshotRepository,
                           UserRepository userRepository,
                           GeminiVisionService geminiVisionService,
                           SignalCombiner signalCombiner,
                           ScoreCalculator scoreCalculator,
                           DailyCycleService dailyCycleService,
                           SummaryService summaryService) {
        this.activityLogRepository = activityLogRepository;
        this.screenshotRepository = screenshotRepository;
        this.userRepository = userRepository;
        this.geminiVisionService = geminiVisionService;
        this.signalCombiner = signalCombiner;
        this.scoreCalculator = scoreCalculator;
        this.dailyCycleService = dailyCycleService;
        this.summaryService = summaryService;
    }

    @Transactional
    public ActivityLogResponse captureActivity(User user, CaptureRequest request) {
        Instant now = Instant.now();

        // 1. First capture anchor for rolling 24h cycle
        if (user.getTrackingStartedAt() == null) {
            user.setTrackingStartedAt(now);
            user = userRepository.save(user);
            logger.info("User {} initialized rolling cycle anchor at {}", user.getId(), now);
        }

        Instant recordedAt = parseTimestamp(request.getTimestamp(), now);
        Instant cycleStartAt = dailyCycleService.getCurrentCycle(user, recordedAt).getCycleStartAt();
        String domain = ScoreCalculator.cleanDomain(request.getUrl());

        // 2. Decode and save screenshot if provided
        byte[] imageBytes = null;
        Screenshot screenshot = null;
        if (request.getScreenshotBase64() != null && !request.getScreenshotBase64().trim().isEmpty()) {
            try {
                String cleanBase64 = cleanBase64(request.getScreenshotBase64());
                imageBytes = Base64.getDecoder().decode(cleanBase64);
                screenshot = new Screenshot(user, imageBytes, imageBytes.length, recordedAt);
                screenshot = screenshotRepository.save(screenshot);
            } catch (Exception e) {
                logger.warn("Failed to decode screenshot base64 for user {}: {}", user.getId(), e.getMessage());
            }
        }

        // 3. Extract 5 structured signals via GeminiVisionService (or domain bypass)
        GeminiSignalResult signals = geminiVisionService.analyzeScreenshot(imageBytes, request.getUrl(), request.getTitle());

        // 4. Combine signals deterministically into final Category
        SignalCombiner.SignalCombinationResult combo = signalCombiner.combine(signals, domain);
        Category finalCategory = combo.getFinalCategory();

        // 5. Calculate deterministic productivity score
        ScoreCalculator.ScoreResult scoreResult = scoreCalculator.calculateScore(domain, finalCategory);

        // 6. Build and save ActivityLog
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setUrl(request.getUrl());
        log.setPageTitle(request.getTitle() != null ? request.getTitle() : domain);
        log.setDomain(domain);
        log.setAiDescription(signals.getPrimaryActivity());
        log.setCategory(finalCategory);
        log.setIsFocusedWork(signals.getIsFocusedWork());
        log.setIsPassiveConsumption(signals.getIsPassiveConsumption());
        log.setAiConfidence(signals.getConfidence());
        log.setProductivityScore(scoreResult.getScore());
        log.setScoreSource(scoreResult.getScoreSource());
        log.setKeywords(signals.getKeywords());
        log.setScreenshot(screenshot);
        log.setDurationSeconds(20);
        log.setRecordedAt(recordedAt);
        log.setCycleStartAt(cycleStartAt);

        log = activityLogRepository.save(log);

        // 7. Update DailySummary for the open rolling cycle
        try {
            summaryService.updateCurrentCycleSummary(user, cycleStartAt);
        } catch (Exception ex) {
            logger.error("Failed to update summary rollup for user {}: {}", user.getId(), ex.getMessage());
        }

        return toResponse(log);
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityLogResponse> getLogs(User user, Instant cycleStartAt, Category category, Pageable pageable) {
        Instant effectiveCycleStart = cycleStartAt != null ? cycleStartAt : dailyCycleService.getCurrentCycleStart(user);
        Page<ActivityLog> page;
        if (effectiveCycleStart != null && category != null) {
            page = activityLogRepository.findByUserAndCycleStartAtAndCategory(user, effectiveCycleStart, category, pageable);
        } else if (effectiveCycleStart != null) {
            page = activityLogRepository.findByUserAndCycleStartAt(user, effectiveCycleStart, pageable);
        } else if (category != null) {
            page = activityLogRepository.findByUserAndCategory(user, category, pageable);
        } else {
            page = activityLogRepository.findByUser(user, pageable);
        }

        List<ActivityLogResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(), page.isLast());
    }

    @Transactional(readOnly = true)
    public List<ActivityLogResponse> getTimeline(User user, Instant cycleStartAt) {
        Instant effectiveCycleStart = cycleStartAt != null ? cycleStartAt : dailyCycleService.getCurrentCycleStart(user);
        List<ActivityLog> logs = activityLogRepository.findByUserAndCycleStartAtOrderByRecordedAtDesc(user, effectiveCycleStart);
        return logs.stream().limit(100).map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ActivityLogResponse getLogById(User user, Long id) {
        ActivityLog log = activityLogRepository.findById(id)
                .filter(l -> l.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Activity log not found with id: " + id));
        return toResponse(log);
    }

    public ActivityLogResponse toResponse(ActivityLog log) {
        ActivityLogResponse resp = new ActivityLogResponse();
        resp.setId(log.getId());
        resp.setUrl(log.getUrl());
        resp.setDomain(log.getDomain());
        resp.setPageTitle(log.getPageTitle());
        resp.setAiDescription(log.getAiDescription());
        resp.setCategory(log.getCategory());
        resp.setIsFocusedWork(log.getIsFocusedWork());
        resp.setIsPassiveConsumption(log.getIsPassiveConsumption());
        resp.setAiConfidence(log.getAiConfidence());
        resp.setProductivityScore(log.getProductivityScore());
        resp.setScoreSource(log.getScoreSource());
        resp.setKeywords(log.getKeywords());
        resp.setScreenshotId(log.getScreenshot() != null ? log.getScreenshot().getId() : null);
        resp.setDurationSeconds(log.getDurationSeconds());
        resp.setRecordedAt(log.getRecordedAt());
        resp.setCycleStartAt(log.getCycleStartAt());
        return resp;
    }

    private String cleanBase64(String raw) {
        String cleaned = raw.trim();
        int commaIndex = cleaned.indexOf(',');
        if (commaIndex != -1 && cleaned.substring(0, commaIndex).contains("base64")) {
            cleaned = cleaned.substring(commaIndex + 1);
        }
        return cleaned.replaceAll("\\s", "");
    }

    private Instant parseTimestamp(String timestampStr, Instant defaultInstant) {
        if (timestampStr == null || timestampStr.trim().isEmpty()) {
            return defaultInstant;
        }
        try {
            return Instant.parse(timestampStr.trim());
        } catch (Exception e) {
            return defaultInstant;
        }
    }
}
