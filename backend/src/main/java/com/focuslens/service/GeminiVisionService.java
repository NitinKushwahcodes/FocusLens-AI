package com.focuslens.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.focuslens.config.GeminiConfig;
import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.Category;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GeminiVisionService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiVisionService.class);
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s";

    private final GeminiConfig geminiConfig;
    private final ScoreCalculator scoreCalculator;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // Per-key rate limiting sliding window: key -> Deque of request timestamps in the last 60s
    private final Map<String, Deque<Instant>> keyRequestWindows = new ConcurrentHashMap<>();
    // Per-key cooldown tracker: key -> cooldown expiry timestamp
    private final Map<String, Instant> keyCooldowns = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public GeminiVisionService(GeminiConfig geminiConfig, ScoreCalculator scoreCalculator) {
        this.geminiConfig = geminiConfig;
        this.scoreCalculator = scoreCalculator;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public GeminiVisionService(GeminiConfig geminiConfig, ScoreCalculator scoreCalculator, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.geminiConfig = geminiConfig;
        this.scoreCalculator = scoreCalculator;
        this.restTemplate = restTemplate != null ? restTemplate : new RestTemplate();
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public GeminiSignalResult analyzeScreenshot(byte[] imageBytes, String url, String pageTitle) {
        String domain = ScoreCalculator.cleanDomain(url);

        // Step 1: Check Domain Override Table first (Bypass Gemini to save quota and ensure stability)
        Optional<ScoreCalculator.DomainRule> overrideOpt = scoreCalculator.findDomainRule(domain);
        if (overrideOpt.isPresent()) {
            ScoreCalculator.DomainRule rule = overrideOpt.get();
            logger.info("Domain override matched for '{}': category={}, bypass Gemini AI call", domain, rule.getCategory());
            List<String> keywords = new ArrayList<>(Arrays.asList(domain, rule.getCategory().name().toLowerCase()));
            String description = String.format("Engaged in %s on %s", rule.getCategory().name().toLowerCase(), domain);
            return GeminiSignalResult.createSyntheticOverride(
                    rule.getCategory(),
                    rule.isFocusedWork(),
                    rule.isPassiveConsumption(),
                    description,
                    keywords
            );
        }

        // Step 2: If image data is empty or missing, return standard fallback
        if (imageBytes == null || imageBytes.length == 0) {
            logger.warn("No screenshot image data provided for URL: {}", url);
            return GeminiSignalResult.createFallback("Screenshot image data empty");
        }

        List<String> keys = geminiConfig.getApiKeys();
        if (keys.isEmpty()) {
            logger.warn("No Gemini API keys configured. Using fallback signal set.");
            return GeminiSignalResult.createFallback("No Gemini API keys configured");
        }

        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        String prompt = buildPrompt(url, pageTitle);

        // Step 3: Try all available keys with rate limiting & rotation
        List<String> orderedKeys = getPrioritizedKeys(keys);

        for (String apiKey : orderedKeys) {
            if (isKeyCoolingDown(apiKey)) {
                continue;
            }

            if (!acquireRateLimitSlot(apiKey)) {
                logger.debug("Rate limit exceeded for key ...{}, attempting next key", maskKey(apiKey));
                continue;
            }

            try {
                GeminiSignalResult result = callGeminiApi(apiKey, prompt, base64Image);
                if (result != null) {
                    logger.info("Successfully analyzed screenshot for '{}' with Gemini. Confidence={}", domain, result.getConfidence());
                    return result;
                }
            } catch (HttpStatusCodeException httpEx) {
                logger.warn("Gemini API error (HTTP {}) for key ...{}: {}", httpEx.getStatusCode(), maskKey(apiKey), httpEx.getResponseBodyAsString());
                markKeyCoolingDown(apiKey, Duration.ofSeconds(60));
            } catch (Exception ex) {
                logger.warn("Gemini call exception for key ...{}: {}", maskKey(apiKey), ex.getMessage());
                markKeyCoolingDown(apiKey, Duration.ofSeconds(60));
            }
        }

        // Step 4: All keys exhausted or failed
        logger.warn("All Gemini API keys exhausted or rate-limited for URL '{}'. Using fallback signal set.", url);
        return GeminiSignalResult.createFallback("AI analysis unavailable (rate limit or connection error)");
    }

    private GeminiSignalResult callGeminiApi(String apiKey, String prompt, String base64Image) throws Exception {
        String endpoint = String.format(GEMINI_API_URL, geminiConfig.getModel(), apiKey);

        Map<String, Object> textPart = Collections.singletonMap("text", prompt);
        Map<String, Object> inlineData = new HashMap<>();
        inlineData.put("mime_type", "image/jpeg");
        inlineData.put("data", base64Image);
        Map<String, Object> imagePart = Collections.singletonMap("inline_data", inlineData);

        Map<String, Object> content = Collections.singletonMap("parts", Arrays.asList(textPart, imagePart));
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", Collections.singletonList(content));

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", 0.2);
        generationConfig.put("maxOutputTokens", 500);
        requestBody.put("generationConfig", generationConfig);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(endpoint, entity, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            return null;
        }

        return parseGeminiResponse(response.getBody());
    }

    public GeminiSignalResult parseGeminiResponse(String responseJson) {
        try {
            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                return GeminiSignalResult.createFallback("Empty candidates in Gemini response");
            }

            JsonNode textNode = candidates.get(0).path("content").path("parts").get(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().isEmpty()) {
                return GeminiSignalResult.createFallback("Missing text payload in Gemini response");
            }

            String rawText = textNode.asText().trim();
            String cleanJson = stripMarkdownCodeFences(rawText);

            JsonNode parsedObj = objectMapper.readTree(cleanJson);

            String primaryActivity = parsedObj.path("primary_activity").asText("Browsing web page");
            String rawCategory = parsedObj.path("category").asText("OTHER").toUpperCase().trim();
            Category category = parseCategory(rawCategory);

            boolean isFocusedWork = parseBooleanDefensive(parsedObj.path("is_focused_work"), false);
            boolean isPassiveConsumption = parseBooleanDefensive(parsedObj.path("is_passive_consumption"), false);

            int confidence = parseConfidenceDefensive(parsedObj.path("confidence"), 50);

            List<String> keywords = new ArrayList<>();
            JsonNode kwNode = parsedObj.path("keywords");
            if (kwNode.isArray()) {
                for (int i = 0; i < Math.min(5, kwNode.size()); i++) {
                    String kw = kwNode.get(i).asText().trim();
                    if (!kw.isEmpty()) {
                        keywords.add(kw);
                    }
                }
            }

            return new GeminiSignalResult(
                    primaryActivity,
                    category,
                    isFocusedWork,
                    isPassiveConsumption,
                    confidence,
                    keywords
            );
        } catch (Exception e) {
            logger.warn("Failed to parse Gemini response JSON: {}. Using fallback.", e.getMessage());
            return GeminiSignalResult.createFallback("Failed to parse AI response");
        }
    }

    public static String stripMarkdownCodeFences(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }

    private Category parseCategory(String rawCategory) {
        try {
            return Category.valueOf(rawCategory);
        } catch (Exception e) {
            return Category.OTHER;
        }
    }

    private boolean parseBooleanDefensive(JsonNode node, boolean defaultValue) {
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        if (node.isTextual()) {
            String text = node.asText().trim().toLowerCase();
            if ("true".equals(text) || "1".equals(text) || "yes".equals(text)) return true;
            if ("false".equals(text) || "0".equals(text) || "no".equals(text)) return false;
        }
        if (node.isNumber()) {
            return node.asInt() == 1;
        }
        return defaultValue;
    }

    private int parseConfidenceDefensive(JsonNode node, int defaultValue) {
        if (node.isNumber()) {
            return Math.max(0, Math.min(100, node.asInt()));
        }
        if (node.isTextual()) {
            try {
                int val = Integer.parseInt(node.asText().replaceAll("[^0-9]", ""));
                return Math.max(0, Math.min(100, val));
            } catch (Exception ignored) {
            }
        }
        return defaultValue;
    }

    private String buildPrompt(String url, String title) {
        return "You are analyzing a single browser screenshot for an activity-tracking tool that helps a\n" +
                "person understand their own screen time. Be precise and conservative — if you are not sure,\n" +
                "say so honestly in the confidence field rather than guessing.\n\n" +
                "Context:\n" +
                "- URL: " + (url != null ? url : "unknown") + "\n" +
                "- Page title: " + (title != null ? title : "unknown") + "\n\n" +
                "Look carefully at the screenshot and determine:\n" +
                "1. What is the person actually doing right now? Describe in one specific sentence — name the\n" +
                "   actual app, site, or content visible, not a generic guess. Example of good: \"Reading a pull\n" +
                "   request diff on GitHub for a Node.js backend.\" Example of bad: \"Using a website.\"\n" +
                "2. Which single category best fits: CODING (writing/reading code, IDEs, technical docs,\n" +
                "   terminals), LEARNING (courses, tutorials, research, structured educational reading), WORK\n" +
                "   (email, docs, spreadsheets, chat apps, calendars, meetings), ENTERTAINMENT (social media,\n" +
                "   video streaming, games), BROWSING (news, shopping, general reading with no clear task), or\n" +
                "   OTHER (does not fit any of the above).\n" +
                "3. is_focused_work: true only if this looks like active, engaged work or learning — typing,\n" +
                "   reading with clear intent, writing. false for passive or aimless activity.\n" +
                "4. is_passive_consumption: true if the person appears to be watching or scrolling without\n" +
                "   active interaction — video playing, feed scrolling, idle tab. false otherwise. A screenshot\n" +
                "   can be false for both is_focused_work and is_passive_consumption (e.g. mid-scroll on a\n" +
                "   shopping site deciding what to buy) — don't force one to be true just because the other is false.\n" +
                "5. confidence: how sure are you about this read, 0-100. Screenshots that are ambiguous, partially\n" +
                "   obscured, or show a generic/blank page should get LOW confidence (below 40), not a default\n" +
                "   guess dressed up as certainty.\n\n" +
                "Respond ONLY with valid JSON, no markdown formatting, no code fences, no extra text:\n" +
                "{\n" +
                "  \"primary_activity\": \"one specific sentence\",\n" +
                "  \"category\": \"CODING | LEARNING | WORK | ENTERTAINMENT | BROWSING | OTHER\",\n" +
                "  \"is_focused_work\": true or false,\n" +
                "  \"is_passive_consumption\": true or false,\n" +
                "  \"confidence\": integer 0-100,\n" +
                "  \"keywords\": [\"up to 5 short keywords\"]\n" +
                "}";
    }

    private synchronized boolean acquireRateLimitSlot(String apiKey) {
        Instant now = Instant.now();
        Instant oneMinuteAgo = now.minus(Duration.ofMinutes(1));

        Deque<Instant> timestamps = keyRequestWindows.computeIfAbsent(apiKey, k -> new ArrayDeque<>());

        // Purge timestamps older than 60 seconds
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(oneMinuteAgo)) {
            timestamps.pollFirst();
        }

        if (timestamps.size() < geminiConfig.getRateLimitPerKeyPerMinute()) {
            timestamps.addLast(now);
            return true;
        }

        return false;
    }

    private boolean isKeyCoolingDown(String apiKey) {
        Instant cooldownUntil = keyCooldowns.get(apiKey);
        if (cooldownUntil == null) {
            return false;
        }
        if (Instant.now().isAfter(cooldownUntil)) {
            keyCooldowns.remove(apiKey);
            return false;
        }
        return true;
    }

    private void markKeyCoolingDown(String apiKey, Duration duration) {
        keyCooldowns.put(apiKey, Instant.now().plus(duration));
    }

    private List<String> getPrioritizedKeys(List<String> keys) {
        List<String> sorted = new ArrayList<>(keys);
        Instant now = Instant.now();
        Instant oneMinuteAgo = now.minus(Duration.ofMinutes(1));

        sorted.sort((k1, k2) -> {
            boolean cd1 = isKeyCoolingDown(k1);
            boolean cd2 = isKeyCoolingDown(k2);
            if (cd1 != cd2) return cd1 ? 1 : -1;

            int size1 = getActiveWindowSize(k1, oneMinuteAgo);
            int size2 = getActiveWindowSize(k2, oneMinuteAgo);
            return Integer.compare(size1, size2);
        });

        return sorted;
    }

    private int getActiveWindowSize(String apiKey, Instant oneMinuteAgo) {
        Deque<Instant> deque = keyRequestWindows.get(apiKey);
        if (deque == null) return 0;
        int count = 0;
        for (Instant t : deque) {
            if (!t.isBefore(oneMinuteAgo)) {
                count++;
            }
        }
        return count;
    }

    private String maskKey(String key) {
        if (key == null || key.length() < 6) return "***";
        return key.substring(key.length() - 4);
    }
}
