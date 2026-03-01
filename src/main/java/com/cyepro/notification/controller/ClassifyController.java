package com.cyepro.notification.controller;

import com.cyepro.notification.dto.ClassificationResponse;
import com.cyepro.notification.dto.NotificationRequest;
import com.cyepro.notification.service.ClassifierService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v2/classify")
public class ClassifyController {

    private static final Logger log = LoggerFactory.getLogger(ClassifyController.class);

    @Autowired
    private ClassifierService classifierService;

    @PostMapping
    public ResponseEntity<ClassificationResponse> classify(@RequestBody Map<String, Object> requestMap) {
        log.info("Received request: {}", requestMap);

        try {
            // Manually create NotificationRequest from map
            NotificationRequest request = new NotificationRequest();
            request.setUserId((String) requestMap.get("user_id"));
            request.setEventType((String) requestMap.get("event_type"));
            request.setMessage((String) requestMap.get("message"));
            request.setPriorityHint((String) requestMap.get("priority_hint"));
            request.setChannel((String) requestMap.get("channel"));
            request.setSource((String) requestMap.get("source"));

            ClassificationResponse response = classifierService.classify(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error processing request: {}", e.getMessage());
            throw e;
        }
    }

    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> classifyBulk(@RequestBody Map<String, List<Map<String, Object>>> request) {
        List<Map<String, Object>> events = request.get("events");

        if (events == null || events.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "events must be a non-empty array"));
        }

        if (events.size() > 100) {
            return ResponseEntity.badRequest().body(Map.of("error", "Maximum 100 events per bulk request"));
        }

        List<ClassificationResponse> results = new ArrayList<>();
        for (Map<String, Object> eventMap : events) {
            NotificationRequest req = new NotificationRequest();
            req.setUserId((String) eventMap.get("user_id"));
            req.setEventType((String) eventMap.get("event_type"));
            req.setMessage((String) eventMap.get("message"));
            req.setPriorityHint((String) eventMap.get("priority_hint"));
            req.setChannel((String) eventMap.get("channel"));
            req.setSource((String) eventMap.get("source"));
            results.add(classifierService.classify(req));
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("total", results.size());
        summary.put("now", results.stream().filter(r -> "now".equals(r.getDecision())).count());
        summary.put("later", results.stream().filter(r -> "later".equals(r.getDecision())).count());
        summary.put("never", results.stream().filter(r -> "never".equals(r.getDecision())).count());

        Map<String, Object> response = new HashMap<>();
        response.put("summary", summary);
        response.put("results", results);

        return ResponseEntity.ok(response);
    }
}