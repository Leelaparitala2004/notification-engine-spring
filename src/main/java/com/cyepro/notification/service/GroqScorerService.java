package com.cyepro.notification.service;

import com.cyepro.notification.model.Notification;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GroqScorerService {

    private static final Logger log = LoggerFactory.getLogger(GroqScorerService.class);

    @Value("${spring.ai.openai.api-key}")
    private String apiKey;

    @Value("${spring.ai.openai.base-url}")
    private String baseUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_PROMPT =
            "You are a notification prioritization engine. " +
                    "Given a notification event, you must classify it as: \"now\", \"later\", or \"never\".\n" +
                    "Rules:\n" +
                    "- \"now\": urgent, time-sensitive, security, payments, critical system events\n" +
                    "- \"later\": informational, can wait, non-critical updates\n" +
                    "- \"never\": promotional spam, duplicates, irrelevant content, expired events\n\n" +
                    "Respond ONLY with valid JSON in this exact format:\n" +
                    "{\n" +
                    "  \"decision\": \"now\" | \"later\" | \"never\",\n" +
                    "  \"confidence\": 0.0-1.0,\n" +
                    "  \"reason\": \"brief explanation under 100 chars\"\n" +
                    "}";

    public GroqResult score(Notification notification) {
        try {
            String prompt = String.format(
                    "Classify this notification:\n" +
                            "Event Type: %s\n" +
                            "Priority Hint: %s\n" +
                            "Channel: %s\n" +
                            "Message: %s\n" +
                            "Source: %s\n" +
                            "Current Hour: %d",
                    notification.getEventType(),
                    notification.getPriorityHint(),
                    notification.getChannel(),
                    notification.getMessage().length() > 200 ?
                            notification.getMessage().substring(0, 200) : notification.getMessage(),
                    notification.getSource(),
                    LocalDateTime.now().getHour()
            );

            // Prepare request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "llama-3.3-70b-versatile");
            requestBody.put("messages", List.of(
                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                    Map.of("role", "user", "content", prompt)
            ));
            requestBody.put("temperature", 0.1);
            requestBody.put("max_tokens", 150);

            Map<String, String> responseFormat = new HashMap<>();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);

            // Set headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            ResponseEntity<String> response = restTemplate.exchange(
                    baseUrl + "/chat/completions",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            // Parse response
            JsonNode root = objectMapper.readTree(response.getBody());
            String content = root.path("choices").get(0).path("message").path("content").asText();

            if (content == null || content.isEmpty()) {
                throw new RuntimeException("Empty response from Groq");
            }

            // Parse JSON response
            JsonNode result = objectMapper.readTree(content);
            String decision = result.path("decision").asText();
            double confidence = result.path("confidence").asDouble(0.7);
            String reason = result.path("reason").asText("Groq AI classification");

            if (!List.of("now", "later", "never").contains(decision)) {
                throw new RuntimeException("Invalid decision: " + decision);
            }

            return new GroqResult(true, decision, confidence, reason, "groq_ai");

        } catch (Exception e) {
            log.error("Groq scoring failed: {}", e.getMessage());
            return new GroqResult(false, null, 0, e.getMessage(), "fallback");
        }
    }

    public static class GroqResult {
        private final boolean success;
        private final String decision;
        private final double confidence;
        private final String reason;
        private final String mode;

        public GroqResult(boolean success, String decision, double confidence, String reason, String mode) {
            this.success = success;
            this.decision = decision;
            this.confidence = confidence;
            this.reason = reason;
            this.mode = mode;
        }

        public boolean isSuccess() { return success; }
        public String getDecision() { return decision; }
        public double getConfidence() { return confidence; }
        public String getReason() { return reason; }
        public String getMode() { return mode; }
    }
}