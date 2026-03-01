package com.cyepro.notification.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v2/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;

    @Value("${spring.ai.openai.api-key:}")
    private String groqApiKey;

    public HealthController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "ok");
        response.put("version", "2.0.0");
        response.put("timestamp", LocalDateTime.now().toString());

        Map<String, String> services = new HashMap<>();

        // Check MongoDB
        try {
            mongoTemplate.executeCommand("{ ping: 1 }");
            services.put("mongodb", "connected");
        } catch (Exception e) {
            services.put("mongodb", "disconnected");
        }

        // Check Groq
        services.put("groq", groqApiKey != null && !groqApiKey.isEmpty() ? "configured" : "not_configured");

        response.put("services", services);

        return ResponseEntity.ok(response);
    }
}