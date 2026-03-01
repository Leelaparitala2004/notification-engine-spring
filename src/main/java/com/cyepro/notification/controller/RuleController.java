package com.cyepro.notification.controller;

import com.cyepro.notification.model.Rule;
import com.cyepro.notification.repository.RuleRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v2/rules")
public class RuleController {

    @Autowired
    private RuleRepository ruleRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllRules() {
        List<Rule> rules = ruleRepository.findAllByOrderByPriorityDesc();
        Map<String, Object> response = new HashMap<>();
        response.put("total", rules.size());
        response.put("rules", rules);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createRule(@Valid @RequestBody Rule rule) {
        rule.setCreatedAt(LocalDateTime.now());
        Rule savedRule = ruleRepository.save(rule);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Rule created");
        response.put("rule", savedRule);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateRule(@PathVariable String id, @RequestBody Rule rule) {
        Optional<Rule> existingRule = ruleRepository.findById(id);

        if (existingRule.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        rule.setId(id);
        rule.setCreatedAt(existingRule.get().getCreatedAt());
        Rule updatedRule = ruleRepository.save(rule);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Rule updated");
        response.put("rule", updatedRule);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteRule(@PathVariable String id) {
        if (!ruleRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        ruleRepository.deleteById(id);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Rule deleted");
        response.put("id", id);
        return ResponseEntity.ok(response);
    }
}