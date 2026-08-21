package com.focuslens.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final Instant startTime = Instant.now();

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "FocusLens AI Backend");
        health.put("version", "3.0.0");
        health.put("timestamp", Instant.now().toString());
        health.put("uptimeSince", startTime.toString());
        return ResponseEntity.ok(health);
    }
}
