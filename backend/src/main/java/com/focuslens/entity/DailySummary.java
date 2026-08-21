package com.focuslens.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(
    name = "daily_summaries",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_user_cycle", columnNames = {"user_id", "cycle_start_at"})
    }
)
public class DailySummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "cycle_start_at", nullable = false)
    private Instant cycleStartAt;

    @Column(name = "cycle_end_at", nullable = false)
    private Instant cycleEndAt;

    @Column(name = "total_active_minutes", nullable = false)
    private Integer totalActiveMinutes = 0;

    @Column(name = "productivity_avg", nullable = false)
    private Integer productivityAvg = 0;

    @Column(name = "top_domain", length = 255)
    private String topDomain;

    @Column(name = "top_category", length = 50)
    private String topCategory;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "category_breakdown", columnDefinition = "JSON")
    private Map<String, Object> categoryBreakdown = new HashMap<>();

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "domain_breakdown", columnDefinition = "JSON")
    private Map<String, Object> domainBreakdown = new HashMap<>();

    @Column(name = "ai_daily_summary", columnDefinition = "TEXT")
    private String aiDailySummary;

    @Column(name = "is_complete", nullable = false)
    private Boolean isComplete = false;

    public DailySummary() {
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
        this.categoryBreakdown = categoryBreakdown != null ? categoryBreakdown : new HashMap<>();
    }

    public Map<String, Object> getDomainBreakdown() {
        return domainBreakdown;
    }

    public void setDomainBreakdown(Map<String, Object> domainBreakdown) {
        this.domainBreakdown = domainBreakdown != null ? domainBreakdown : new HashMap<>();
    }

    public String getAiDailySummary() {
        return aiDailySummary;
    }

    public void setAiDailySummary(String aiDailySummary) {
        this.aiDailySummary = aiDailySummary;
    }

    public Boolean getIsComplete() {
        return isComplete;
    }

    public void setIsComplete(Boolean complete) {
        isComplete = complete;
    }
}
