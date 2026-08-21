package com.focuslens.service;

import com.focuslens.dto.GeminiSignalResult;
import com.focuslens.entity.Category;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SignalCombiner {

    private final ScoreCalculator scoreCalculator;

    public static class SignalCombinationResult {
        private final Category finalCategory;
        private final boolean wasDowngraded;
        private final String ruleApplied;

        public SignalCombinationResult(Category finalCategory, boolean wasDowngraded, String ruleApplied) {
            this.finalCategory = finalCategory;
            this.wasDowngraded = wasDowngraded;
            this.ruleApplied = ruleApplied;
        }

        public Category getFinalCategory() {
            return finalCategory;
        }

        public boolean isWasDowngraded() {
            return wasDowngraded;
        }

        public String getRuleApplied() {
            return ruleApplied;
        }
    }

    public SignalCombiner(ScoreCalculator scoreCalculator) {
        this.scoreCalculator = scoreCalculator;
    }

    public SignalCombinationResult combine(GeminiSignalResult signals, String domain) {
        if (signals == null) {
            return new SignalCombinationResult(Category.OTHER, false, "NULL_SIGNALS_FALLBACK");
        }

        // Rule 1: Hard Domain Override check
        if (domain != null && !domain.trim().isEmpty()) {
            Optional<ScoreCalculator.DomainRule> domainRule = scoreCalculator.findDomainRule(domain);
            if (domainRule.isPresent()) {
                return new SignalCombinationResult(
                        domainRule.get().getCategory(),
                        false,
                        "DOMAIN_OVERRIDE_MATCH"
                );
            }
        }

        int confidence = signals.getConfidence();
        boolean focused = signals.getIsFocusedWork();
        boolean passive = signals.getIsPassiveConsumption();
        Category rawCategory = signals.getCategory() != null ? signals.getCategory() : Category.OTHER;

        // Rule 2: Low Confidence (< 40) Coarse Resolution
        // When AI confidence is low, do not trust specific category guesses; use binary engagement signals
        if (confidence < 40) {
            if (focused && !passive) {
                return new SignalCombinationResult(Category.WORK, false, "LOW_CONFIDENCE_FOCUSED_TO_WORK");
            } else if (passive) {
                return new SignalCombinationResult(Category.ENTERTAINMENT, false, "LOW_CONFIDENCE_PASSIVE_TO_ENTERTAINMENT");
            } else {
                return new SignalCombinationResult(Category.OTHER, false, "LOW_CONFIDENCE_NEITHER_TO_OTHER");
            }
        }

        // Rule 3: High Confidence (>= 40) Consistency Check & Passive Downgrade
        // Passive consumption (infinite scroll, video viewing) on coding/learning sites is downgraded to BROWSING
        if ((rawCategory == Category.CODING || rawCategory == Category.LEARNING) && passive) {
            return new SignalCombinationResult(
                    Category.BROWSING,
                    true,
                    "HIGH_CONFIDENCE_PASSIVE_DOWNGRADE_TO_BROWSING"
            );
        }

        // Rule 4: Trust High Confidence AI Category
        return new SignalCombinationResult(rawCategory, false, "HIGH_CONFIDENCE_PASSTHROUGH");
    }
}
