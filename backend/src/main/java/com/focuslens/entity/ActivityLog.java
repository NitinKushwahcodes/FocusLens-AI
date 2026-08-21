package com.focuslens.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "activity_logs",
    indexes = {
        @Index(name = "idx_user_recorded", columnList = "user_id, recorded_at"),
        @Index(name = "idx_user_cycle", columnList = "user_id, cycle_start_at"),
        @Index(name = "idx_user_domain", columnList = "user_id, domain")
    }
)
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(name = "page_title", length = 500)
    private String pageTitle;

    @Column(length = 255)
    private String domain;

    @Column(name = "ai_description", columnDefinition = "TEXT")
    private String aiDescription;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private Category category;

    @Column(name = "is_focused_work")
    private Boolean isFocusedWork;

    @Column(name = "is_passive_consumption")
    private Boolean isPassiveConsumption;

    @Column(name = "ai_confidence")
    private Integer aiConfidence;

    @Column(name = "productivity_score")
    private Integer productivityScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "score_source", length = 50)
    private ScoreSource scoreSource = ScoreSource.CATEGORY_BASE;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "keywords", columnDefinition = "JSON")
    private List<String> keywords = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "screenshot_id")
    private Screenshot screenshot;

    @Column(name = "duration_seconds")
    private Integer durationSeconds = 0;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "cycle_start_at", nullable = false)
    private Instant cycleStartAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ActivityLog() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getPageTitle() {
        return pageTitle;
    }

    public void setPageTitle(String pageTitle) {
        this.pageTitle = pageTitle;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getAiDescription() {
        return aiDescription;
    }

    public void setAiDescription(String aiDescription) {
        this.aiDescription = aiDescription;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Boolean getIsFocusedWork() {
        return isFocusedWork;
    }

    public void setIsFocusedWork(Boolean focusedWork) {
        isFocusedWork = focusedWork;
    }

    public Boolean getIsPassiveConsumption() {
        return isPassiveConsumption;
    }

    public void setIsPassiveConsumption(Boolean passiveConsumption) {
        isPassiveConsumption = passiveConsumption;
    }

    public Integer getAiConfidence() {
        return aiConfidence;
    }

    public void setAiConfidence(Integer aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public Integer getProductivityScore() {
        return productivityScore;
    }

    public void setProductivityScore(Integer productivityScore) {
        this.productivityScore = productivityScore;
    }

    public ScoreSource getScoreSource() {
        return scoreSource;
    }

    public void setScoreSource(ScoreSource scoreSource) {
        this.scoreSource = scoreSource;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords != null ? keywords : new ArrayList<>();
    }

    public Screenshot getScreenshot() {
        return screenshot;
    }

    public void setScreenshot(Screenshot screenshot) {
        this.screenshot = screenshot;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }

    public Instant getCycleStartAt() {
        return cycleStartAt;
    }

    public void setCycleStartAt(Instant cycleStartAt) {
        this.cycleStartAt = cycleStartAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
