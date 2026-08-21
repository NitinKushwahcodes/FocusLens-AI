package com.focuslens.dto;

import com.focuslens.entity.Category;
import com.focuslens.entity.ScoreSource;

import java.time.Instant;
import java.util.List;

public class ActivityLogResponse {

    private Long id;
    private String url;
    private String domain;
    private String pageTitle;
    private String aiDescription;
    private Category category;
    private Boolean isFocusedWork;
    private Boolean isPassiveConsumption;
    private Integer aiConfidence;
    private Integer productivityScore;
    private ScoreSource scoreSource;
    private List<String> keywords;
    private Long screenshotId;
    private Integer durationSeconds;
    private Instant recordedAt;
    private Instant cycleStartAt;

    public ActivityLogResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getPageTitle() {
        return pageTitle;
    }

    public void setPageTitle(String pageTitle) {
        this.pageTitle = pageTitle;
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
        this.keywords = keywords;
    }

    public Long getScreenshotId() {
        return screenshotId;
    }

    public void setScreenshotId(Long screenshotId) {
        this.screenshotId = screenshotId;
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
}
