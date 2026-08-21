package com.focuslens.dto;

import java.time.Instant;
import java.util.Map;

public class DailySummaryResponse {

    private Long id;
    private Instant cycleStartAt;
    private Instant cycleEndAt;
    private Boolean isComplete;
    private Integer totalActiveMinutes;
    private Integer productivityAvg;
    private String topDomain;
    private String topCategory;
    private Map<String, Object> categoryBreakdown;
    private Map<String, Object> domainBreakdown;
    private String aiDailySummary;

    public DailySummaryResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getCycleStartAt() {
        return cycleStartAt;
    }

    public void setCycleStartAt(Instant cycleStartAt) {
        this.cycleStartAt = cycleStartAt;
    }

    public Instant getCycleEndAt() {
        return cycleEndAt;
    }

    public void setCycleEndAt(Instant cycleEndAt) {
        this.cycleEndAt = cycleEndAt;
    }

    public Boolean getIsComplete() {
        return isComplete;
    }

    public void setIsComplete(Boolean complete) {
        isComplete = complete;
    }

    public Integer getTotalActiveMinutes() {
        return totalActiveMinutes;
    }

    public void setTotalActiveMinutes(Integer totalActiveMinutes) {
        this.totalActiveMinutes = totalActiveMinutes;
    }

    public Integer getProductivityAvg() {
        return productivityAvg;
    }

    public void setProductivityAvg(Integer productivityAvg) {
        this.productivityAvg = productivityAvg;
    }

    public String getTopDomain() {
        return topDomain;
    }

    public void setTopDomain(String topDomain) {
        this.topDomain = topDomain;
    }

    public String getTopCategory() {
        return topCategory;
    }

    public void setTopCategory(String topCategory) {
        this.topCategory = topCategory;
    }

    public Map<String, Object> getCategoryBreakdown() {
        return categoryBreakdown;
    }

    public void setCategoryBreakdown(Map<String, Object> categoryBreakdown) {
        this.categoryBreakdown = categoryBreakdown;
    }

    public Map<String, Object> getDomainBreakdown() {
        return domainBreakdown;
    }

    public void setDomainBreakdown(Map<String, Object> domainBreakdown) {
        this.domainBreakdown = domainBreakdown;
    }

    public String getAiDailySummary() {
        return aiDailySummary;
    }

    public void setAiDailySummary(String aiDailySummary) {
        this.aiDailySummary = aiDailySummary;
    }
}
