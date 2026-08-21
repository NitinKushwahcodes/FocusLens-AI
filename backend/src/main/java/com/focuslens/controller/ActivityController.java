package com.focuslens.controller;

import com.focuslens.dto.*;
import com.focuslens.entity.Category;
import com.focuslens.entity.User;
import com.focuslens.service.ActivityService;
import com.focuslens.service.SummaryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;
    private final SummaryService summaryService;

    public ActivityController(ActivityService activityService, SummaryService summaryService) {
        this.activityService = activityService;
        this.summaryService = summaryService;
    }

    @PostMapping("/capture")
    public ResponseEntity<ActivityLogResponse> capture(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CaptureRequest request) {
        ActivityLogResponse response = activityService.captureActivity(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/summary/current")
    public ResponseEntity<DailySummaryResponse> getCurrentSummary(@AuthenticationPrincipal User user) {
        DailySummaryResponse response = summaryService.getCurrentSummary(user);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/summary/history")
    public ResponseEntity<List<DailySummaryResponse>> getSummaryHistory(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "7") int limit) {
        List<DailySummaryResponse> history = summaryService.getSummaryHistory(user, limit);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/logs")
    public ResponseEntity<PageResponse<ActivityLogResponse>> getLogs(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant cycleStartAt,
            @RequestParam(required = false) Category category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "recordedAt"));
        PageResponse<ActivityLogResponse> logs = activityService.getLogs(user, cycleStartAt, category, pageRequest);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/logs/{id}")
    public ResponseEntity<ActivityLogResponse> getLogById(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        ActivityLogResponse log = activityService.getLogById(user, id);
        return ResponseEntity.ok(log);
    }

    @GetMapping("/timeline")
    public ResponseEntity<List<ActivityLogResponse>> getTimeline(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant cycleStartAt) {
        List<ActivityLogResponse> timeline = activityService.getTimeline(user, cycleStartAt);
        return ResponseEntity.ok(timeline);
    }

    @GetMapping("/domains")
    public ResponseEntity<List<DomainStat>> getDomains(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "7") int days) {
        List<DomainStat> stats = summaryService.getDomainStats(user, days);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryStat>> getCategories(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "7") int days) {
        List<CategoryStat> stats = summaryService.getCategoryStats(user, days);
        return ResponseEntity.ok(stats);
    }
}
