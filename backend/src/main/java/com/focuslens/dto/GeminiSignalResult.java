package com.focuslens.dto;

import com.focuslens.entity.Category;

import java.util.ArrayList;
import java.util.List;

public class GeminiSignalResult {

    private String primaryActivity;
    private Category category;
    private Boolean isFocusedWork;
    private Boolean isPassiveConsumption;
    private Integer confidence;
    private List<String> keywords = new ArrayList<>();
    private boolean fallbackUsed = false;

    public GeminiSignalResult() {
    }

    public GeminiSignalResult(String primaryActivity, Category category, Boolean isFocusedWork,
                              Boolean isPassiveConsumption, Integer confidence, List<String> keywords) {
        this.primaryActivity = primaryActivity;
        this.category = category;
        this.isFocusedWork = isFocusedWork;
        this.isPassiveConsumption = isPassiveConsumption;
        this.confidence = confidence;
        this.keywords = keywords != null ? keywords : new ArrayList<>();
    }

    public static GeminiSignalResult createFallback(String reason) {
        GeminiSignalResult result = new GeminiSignalResult(
            reason != null ? reason : "AI analysis unavailable",
            Category.OTHER,
            false,
            false,
            0,
            new ArrayList<>()
        );
        result.setFallbackUsed(true);
        return result;
    }

    public static GeminiSignalResult createSyntheticOverride(Category category, boolean focused, boolean passive, String description, List<String> keywords) {
        return new GeminiSignalResult(
            description != null ? description : "Known domain activity: " + category.name(),
            category,
            focused,
            passive,
            100,
            keywords != null ? keywords : new ArrayList<>()
        );
    }

    public String getPrimaryActivity() {
        return primaryActivity;
    }

    public void setPrimaryActivity(String primaryActivity) {
        this.primaryActivity = primaryActivity;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Boolean getIsFocusedWork() {
        return isFocusedWork != null ? isFocusedWork : false;
    }

    public void setIsFocusedWork(Boolean focusedWork) {
        isFocusedWork = focusedWork;
    }

    public Boolean getIsPassiveConsumption() {
        return isPassiveConsumption != null ? isPassiveConsumption : false;
    }

    public void setIsPassiveConsumption(Boolean passiveConsumption) {
        isPassiveConsumption = passiveConsumption;
    }

    public Integer getConfidence() {
        return confidence != null ? confidence : 0;
    }

    public void setConfidence(Integer confidence) {
        this.confidence = confidence;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords != null ? keywords : new ArrayList<>();
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    public void setFallbackUsed(boolean fallbackUsed) {
        this.fallbackUsed = fallbackUsed;
    }
}
