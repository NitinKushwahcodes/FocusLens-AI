package com.focuslens.service;

import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class SignalCombinerTest {

    private SignalCombiner signalCombiner;
    private ScoreCalculator scoreCalculator;

    @BeforeEach
    void setUp() {
        scoreCalculator = new ScoreCalculator();
        signalCombiner = new SignalCombiner(scoreCalculator);
    }

    @Test
    @DisplayName("Hard domain override bypasses AI signals entirely (e.g. github.com -> CODING)")
    void testDomainOverridePrecedence() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Random text", Category.ENTERTAINMENT, false, true, 20, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "github.com");

        assertEquals(Category.CODING, result.getFinalCategory());
        assertFalse(result.isWasDowngraded());
        assertEquals("DOMAIN_OVERRIDE_MATCH", result.getRuleApplied());
    }

    @Test
    @DisplayName("Low confidence (< 40) + isFocusedWork -> WORK")
    void testLowConfidenceFocusedWork() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Uncertain work activity", Category.BROWSING, true, false, 35, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "customdomain.io");

        assertEquals(Category.WORK, result.getFinalCategory());
        assertEquals("LOW_CONFIDENCE_FOCUSED_TO_WORK", result.getRuleApplied());
    }

    @Test
    @DisplayName("Low confidence (< 40) + isPassiveConsumption -> ENTERTAINMENT")
    void testLowConfidencePassiveConsumption() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Uncertain passive video", Category.CODING, false, true, 30, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "videoportal.org");

        assertEquals(Category.ENTERTAINMENT, result.getFinalCategory());
        assertEquals("LOW_CONFIDENCE_PASSIVE_TO_ENTERTAINMENT", result.getRuleApplied());
    }

    @Test
    @DisplayName("Low confidence (< 40) + neither -> OTHER")
    void testLowConfidenceNeither() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Uncertain page", Category.WORK, false, false, 25, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "unknownsite.net");

        assertEquals(Category.OTHER, result.getFinalCategory());
        assertEquals("LOW_CONFIDENCE_NEITHER_TO_OTHER", result.getRuleApplied());
    }

    @Test
    @DisplayName("High confidence (>= 40) + CODING + isPassiveConsumption -> Downgraded to BROWSING")
    void testHighConfidenceCodingPassiveDowngrade() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Scrolling GitHub trending feed passively", Category.CODING, false, true, 85, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "trendingcode.app");

        assertEquals(Category.BROWSING, result.getFinalCategory());
        assertTrue(result.isWasDowngraded());
        assertEquals("HIGH_CONFIDENCE_PASSIVE_DOWNGRADE_TO_BROWSING", result.getRuleApplied());
    }

    @Test
    @DisplayName("High confidence (>= 40) + active coding -> Passthrough CODING")
    void testHighConfidenceCodingActive() {
        GeminiSignalResult signals = new GeminiSignalResult(
                "Writing TypeScript code in VSCode Web", Category.CODING, true, false, 90, Collections.emptyList()
        );

        SignalCombiner.SignalCombinationResult result = signalCombiner.combine(signals, "vscode.dev");

        assertEquals(Category.CODING, result.getFinalCategory());
        assertFalse(result.isWasDowngraded());
        assertEquals("HIGH_CONFIDENCE_PASSTHROUGH", result.getRuleApplied());
    }
}
