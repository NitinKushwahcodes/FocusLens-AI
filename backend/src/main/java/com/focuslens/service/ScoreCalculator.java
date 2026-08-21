package com.focuslens.service;

import com.focuslens.entity.Category;
import com.focuslens.entity.ScoreSource;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class ScoreCalculator {

    public static class DomainRule {
        private final Category category;
        private final int scoreAdjustment;
        private final boolean isFocusedWork;
        private final boolean isPassiveConsumption;

        public DomainRule(Category category, int scoreAdjustment, boolean isFocusedWork, boolean isPassiveConsumption) {
            this.category = category;
            this.scoreAdjustment = scoreAdjustment;
            this.isFocusedWork = isFocusedWork;
            this.isPassiveConsumption = isPassiveConsumption;
        }

        public Category getCategory() {
            return category;
        }

        public int getScoreAdjustment() {
            return scoreAdjustment;
        }

        public boolean isFocusedWork() {
            return isFocusedWork;
        }

        public boolean isPassiveConsumption() {
            return isPassiveConsumption;
        }
    }

    public static class ScoreResult {
        private final int score;
        private final ScoreSource scoreSource;

        public ScoreResult(int score, ScoreSource scoreSource) {
            this.score = score;
            this.scoreSource = scoreSource;
        }

        public int getScore() {
            return score;
        }

        public ScoreSource getScoreSource() {
            return scoreSource;
        }
    }

    private static final Map<Category, Integer> BASE_SCORES;
    private static final Map<String, DomainRule> DOMAIN_OVERRIDES;

    static {
        // Base category productivity scores
        Map<Category, Integer> bases = new EnumMap<>(Category.class);
        bases.put(Category.CODING, 90);
        bases.put(Category.LEARNING, 80);
        bases.put(Category.WORK, 75);
        bases.put(Category.OTHER, 50);
        bases.put(Category.BROWSING, 35);
        bases.put(Category.ENTERTAINMENT, 15);
        BASE_SCORES = Collections.unmodifiableMap(bases);

        // 35+ Domain Override Rules
        Map<String, DomainRule> overrides = new HashMap<>();

        // CODING (+5 adjustment, focused=true, passive=false)
        overrides.put("github.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("leetcode.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("codeforces.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("stackoverflow.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("developer.mozilla.org", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("localhost", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("127.0.0.1", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("gitlab.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("bitbucket.org", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("npmjs.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("kaggle.com", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("huggingface.co", new DomainRule(Category.CODING, 5, true, false));
        overrides.put("stackexchange.com", new DomainRule(Category.CODING, 5, true, false));

        // LEARNING (+5 adjustment, focused=true, passive=false)
        overrides.put("coursera.org", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("udemy.com", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("khanacademy.org", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("w3schools.com", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("edx.org", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("geeksforgeeks.org", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("freecodecamp.org", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("mit.edu", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("stanford.edu", new DomainRule(Category.LEARNING, 5, true, false));
        overrides.put("iitg.ac.in", new DomainRule(Category.LEARNING, 5, true, false));

        // WORK (0 adjustment, focused=true, passive=false)
        overrides.put("docs.google.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("sheets.google.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("drive.google.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("notion.so", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("slack.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("mail.google.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("calendar.google.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("zoom.us", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("teams.microsoft.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("trello.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("asana.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("jira.atlassian.com", new DomainRule(Category.WORK, 0, true, false));
        overrides.put("figma.com", new DomainRule(Category.WORK, 0, true, false));

        // ENTERTAINMENT (0 adjustment, focused=false, passive=true)
        overrides.put("instagram.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("facebook.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("x.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("twitter.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("reddit.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("netflix.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("primevideo.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("hotstar.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("twitch.tv", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("tiktok.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));
        overrides.put("spotify.com", new DomainRule(Category.ENTERTAINMENT, 0, false, true));

        // BROWSING (0 adjustment, focused=false, passive=false)
        overrides.put("amazon.in", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("amazon.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("flipkart.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("timesofindia.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("ndtv.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("cnn.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("bbc.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("ebay.com", new DomainRule(Category.BROWSING, 0, false, false));
        overrides.put("myntra.com", new DomainRule(Category.BROWSING, 0, false, false));

        // Note: youtube.com has NO forced override to allow AI vision + SignalCombiner to decide dynamically.
        DOMAIN_OVERRIDES = Collections.unmodifiableMap(overrides);
    }

    public static String cleanDomain(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        String cleaned = raw.trim().toLowerCase();
        if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            try {
                URI uri = URI.create(cleaned);
                String host = uri.getHost();
                if (host != null) {
                    cleaned = host;
                }
            } catch (Exception ignored) {
            }
        }
        if (cleaned.startsWith("www.")) {
            cleaned = cleaned.substring(4);
        }
        // strip port if present
        int colonIdx = cleaned.indexOf(':');
        if (colonIdx != -1) {
            cleaned = cleaned.substring(0, colonIdx);
        }
        return cleaned;
    }

    public Optional<DomainRule> findDomainRule(String domain) {
        String clean = cleanDomain(domain);
        if (clean.isEmpty()) {
            return Optional.empty();
        }

        // Exact match
        if (DOMAIN_OVERRIDES.containsKey(clean)) {
            return Optional.of(DOMAIN_OVERRIDES.get(clean));
        }

        // Subdomain matching (e.g. sub.docs.google.com -> docs.google.com or google.com)
        for (Map.Entry<String, DomainRule> entry : DOMAIN_OVERRIDES.entrySet()) {
            String ruleDomain = entry.getKey();
            if (clean.endsWith("." + ruleDomain)) {
                return Optional.of(entry.getValue());
            }
        }

        return Optional.empty();
    }

    public ScoreResult calculateScore(String domain, Category finalCategory) {
        Category effectiveCategory = finalCategory != null ? finalCategory : Category.OTHER;
        Optional<DomainRule> ruleOpt = findDomainRule(domain);

        if (ruleOpt.isPresent()) {
            DomainRule rule = ruleOpt.get();
            int base = BASE_SCORES.getOrDefault(rule.getCategory(), 50);
            int finalScore = clamp(base + rule.getScoreAdjustment());
            return new ScoreResult(finalScore, ScoreSource.DOMAIN_OVERRIDE);
        }

        int base = BASE_SCORES.getOrDefault(effectiveCategory, 50);
        int finalScore = clamp(base);
        return new ScoreResult(finalScore, ScoreSource.CATEGORY_BASE);
    }

    public int getCategoryBaseScore(Category category) {
        return BASE_SCORES.getOrDefault(category, 50);
    }

    private int clamp(int val) {
        return Math.max(0, Math.min(100, val));
    }
}
