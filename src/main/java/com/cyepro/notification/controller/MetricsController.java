package com.cyepro.notification.controller;

import com.cyepro.notification.repository.DecisionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2/metrics")
public class MetricsController {

    @Autowired
    private DecisionRepository decisionRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getMetrics() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Get totals by decision
            List<Map<String, Object>> decisionTotals = decisionRepository.getDecisionTotals();
            Map<String, Long> totalsMap = new HashMap<>();
            long total = 0;

            for (Map<String, Object> item : decisionTotals) {
                String decision = (String) item.get("_id");
                Object countObj = item.get("count");
                Long count = 0L;

                if (countObj instanceof Integer) {
                    count = ((Integer) countObj).longValue();
                } else if (countObj instanceof Long) {
                    count = (Long) countObj;
                } else if (countObj instanceof Double) {
                    count = ((Double) countObj).longValue();
                }

                totalsMap.put(decision, count);
                total += count;
            }

            Map<String, Object> totals = new HashMap<>();
            totals.put("now", totalsMap.getOrDefault("now", 0L));
            totals.put("later", totalsMap.getOrDefault("later", 0L));
            totals.put("never", totalsMap.getOrDefault("never", 0L));
            totals.put("total", total);

            response.put("totals", totals);
            response.put("by_processing_mode", new HashMap<>());
            response.put("by_suppression_reason", new HashMap<>());
            response.put("hourly_trend_24h", new HashMap<>());
            response.put("generated_at", LocalDateTime.now().toString());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("error", e.getMessage());
            response.put("status", "error");
            return ResponseEntity.status(500).body(response);
        }
    }
}