package com.focuslens.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.focuslens.config.GeminiConfig;
import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiVisionServiceTest {

    private GeminiVisionService geminiVisionService;
    private ScoreCalculator scoreCalculator;

    @BeforeEach
    void setUp() {
        scoreCalculator = new ScoreCalculator();
        GeminiConfig config = new GeminiConfig("testKey1,testKey2", "gemini-1.5-flash", 15);
        geminiVisionService = new GeminiVisionService(config, scoreCalculator);
    }

    @Test
    @DisplayName("Domain override short-circuits before any Gemini HTTP call and returns synthetic signals")
    void testDomainOverrideShortCircuit() {
        byte[] dummyImage = new byte[]{1, 2, 3, 4};
        GeminiSignalResult result = geminiVisionService.analyzeScreenshot(dummyImage, "https://github.com/torvalds/linux", "Linux Repo");

        assertEquals(Category.CODING, result.getCategory());
        assertEquals(100, result.getConfidence());
        assertTrue(result.getIsFocusedWork());
        assertFalse(result.getIsPassiveConsumption());
        assertFalse(result.isFallbackUsed());
    }

    @Test
    @DisplayName("Markdown code fences are properly stripped from raw response")
    void testStripMarkdownCodeFences() {
        String fenced = "```json\n{\"primary_activity\": \"Testing\", \"confidence\": 90}\n```";
        String clean = GeminiVisionService.stripMarkdownCodeFences(fenced);
        assertEquals("{\"primary_activity\": \"Testing\", \"confidence\": 90}", clean);
    }

    @Test
    @DisplayName("Parses defensive boolean strings and confidence clamping")
    void testParseGeminiResponseDefensive() {
        String mockResponseJson = "{\n" +
                "  \"candidates\": [{\n" +
                "    \"content\": {\n" +
                "      \"parts\": [{\n" +
                "        \"text\": \"```json\\n{\\n  \\\"primary_activity\\\": \\\"Writing Java unit tests\\\",\\n  \\\"category\\\": \\\"CODING\\\",\\n  \\\"is_focused_work\\\": \\\"true\\\",\\n  \\\"is_passive_consumption\\\": \\\"false\\\",\\n  \\\"confidence\\\": 120,\\n  \\\"keywords\\\": [\\\"java\\\", \\\"junit\\\"]\\n}\\n```\"\n" +
                "      }]\n" +
                "    }\n" +
                "  }]\n" +
                "}";

        GeminiSignalResult result = geminiVisionService.parseGeminiResponse(mockResponseJson);

        assertEquals("Writing Java unit tests", result.getPrimaryActivity());
        assertEquals(Category.CODING, result.getCategory());
        assertTrue(result.getIsFocusedWork());
        assertFalse(result.getIsPassiveConsumption());
        assertEquals(100, result.getConfidence()); // Clamped to 100
        assertEquals(2, result.getKeywords().size());
    }

    @Test
    @DisplayName("Malformed JSON response returns fallback signal set without crashing")
    void testMalformedJsonReturnsFallback() {
        String badResponse = "{\"candidates\": [{\"content\": {\"parts\": [{\"text\": \"Not valid JSON\"}]}}]}";
        GeminiSignalResult result = geminiVisionService.parseGeminiResponse(badResponse);

        assertEquals(Category.OTHER, result.getCategory());
        assertEquals(0, result.getConfidence());
        assertTrue(result.isFallbackUsed());
    }
}
