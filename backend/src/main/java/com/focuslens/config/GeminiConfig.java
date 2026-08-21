package com.focuslens.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
public class GeminiConfig {

    private final List<String> apiKeys;
    private final String model;
    private final int rateLimitPerKeyPerMinute;

    public GeminiConfig(
            @Value("${gemini.api.keys:}") String keysString,
            @Value("${gemini.model:gemini-1.5-flash}") String model,
            @Value("${gemini.rate-limit.per-key-per-minute:15}") int rateLimitPerKeyPerMinute) {
        
        this.model = model;
        this.rateLimitPerKeyPerMinute = rateLimitPerKeyPerMinute;
        
        if (keysString != null && !keysString.trim().isEmpty()) {
            this.apiKeys = Arrays.stream(keysString.split(","))
                    .map(String::trim)
                    .filter(k -> !k.isEmpty())
                    .collect(Collectors.toList());
        } else {
            this.apiKeys = new ArrayList<>();
        }
    }

    public List<String> getApiKeys() {
        return apiKeys;
    }

    public String getModel() {
        return model;
    }

    public int getRateLimitPerKeyPerMinute() {
        return rateLimitPerKeyPerMinute;
    }
}
