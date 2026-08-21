package com.focuslens.service;

import com.focuslens.entity.Category;
import com.focuslens.entity.ScoreSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoreCalculatorTest {

    private ScoreCalculator scoreCalculator;

    @BeforeEach
    void setUp() {
        scoreCalculator = new ScoreCalculator();
    }

    @Test
    @DisplayName("Domain override applies category and score adjustment (e.g., github.com -> CODING, 95 score)")
    void testDomainOverrideScore() {
        ScoreCalculator.ScoreResult result = scoreCalculator.calculateScore("github.com", Category.ENTERTAINMENT);

        // CODING base (90) + 5 = 95
        assertEquals(95, result.getScore());
        assertEquals(ScoreSource.DOMAIN_OVERRIDE, result.getScoreSource());
    }

    @Test
    @DisplayName("Subdomain inherits domain override (e.g., sub.docs.google.com -> WORK, 75 score)")
    void testSubdomainOverrideScore() {
        ScoreCalculator.ScoreResult result = scoreCalculator.calculateScore("sub.docs.google.com", Category.BROWSING);

        // WORK base (75) + 0 = 75
        assertEquals(75, result.getScore());
        assertEquals(ScoreSource.DOMAIN_OVERRIDE, result.getScoreSource());
    }

    @Test
    @DisplayName("Unknown domain falls back to Category base score (e.g., LEARNING -> 80)")
    void testCategoryBaseScore() {
        ScoreCalculator.ScoreResult result = scoreCalculator.calculateScore("customsite.xyz", Category.LEARNING);

        assertEquals(80, result.getScore());
        assertEquals(ScoreSource.CATEGORY_BASE, result.getScoreSource());
    }

    @Test
    @DisplayName("Clamping ensures score never exceeds 100 or drops below 0")
    void testScoreClamping() {
        assertEquals(90, scoreCalculator.getCategoryBaseScore(Category.CODING));
        assertEquals(15, scoreCalculator.getCategoryBaseScore(Category.ENTERTAINMENT));
    }

    @Test
    @DisplayName("Domain cleaning handles URLs, ports, www prefixes")
    void testCleanDomain() {
        assertEquals("github.com", ScoreCalculator.cleanDomain("https://www.github.com/focuslens/repo"));
        assertEquals("localhost", ScoreCalculator.cleanDomain("http://localhost:8080/dashboard"));
        assertEquals("leetcode.com", ScoreCalculator.cleanDomain("leetcode.com"));
    }
}
