package com.cyepro.notification.controller;

import com.cyepro.notification.model.Decision;
import com.cyepro.notification.repository.DecisionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v2/history")
public class HistoryController {

    @Autowired
    private DecisionRepository decisionRepository;

    @GetMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> getUserHistory(
            @PathVariable String userId,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String decision) {

        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Decision> decisionsPage;

        if (decision != null && !decision.isEmpty()) {
            decisionsPage = decisionRepository.findByUserIdAndDecision(userId, decision, pageable);
        } else {
            decisionsPage = decisionRepository.findByUserId(userId, pageable);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("total", decisionsPage.getTotalElements());
        response.put("page", page);
        response.put("pages", decisionsPage.getTotalPages());
        response.put("decisions", decisionsPage.getContent());

        return ResponseEntity.ok(response);
    }
}