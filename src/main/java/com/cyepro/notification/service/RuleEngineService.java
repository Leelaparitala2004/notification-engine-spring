package com.cyepro.notification.service;

import com.cyepro.notification.model.Notification;
import com.cyepro.notification.model.Rule;
import com.cyepro.notification.repository.RuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RuleEngineService {

    @Autowired
    private RuleRepository ruleRepository;

    private boolean isHourInRange(int hour, List<Integer> range) {
        if (range == null || range.size() != 2) return false;
        int start = range.get(0);
        int end = range.get(1);
        if (start <= end) {
            return hour >= start && hour <= end;
        } else {
            // Overnight range e.g. [22, 8]
            return hour >= start || hour <= end;
        }
    }

    private boolean matchesCondition(Notification notification, Rule.Conditions conditions) {
        int currentHour = LocalDateTime.now().getHour();

        if (conditions.getEventType() != null && !conditions.getEventType().isEmpty()) {
            if (!conditions.getEventType().contains(notification.getEventType())) return false;
        }
        if (conditions.getSource() != null && !conditions.getSource().isEmpty()) {
            if (!conditions.getSource().contains(notification.getSource())) return false;
        }
        if (conditions.getChannel() != null && !conditions.getChannel().isEmpty()) {
            if (!conditions.getChannel().contains(notification.getChannel())) return false;
        }
        if (conditions.getPriorityHint() != null && !conditions.getPriorityHint().isEmpty()) {
            if (!conditions.getPriorityHint().contains(notification.getPriorityHint())) return false;
        }
        if (conditions.getUserId() != null && !conditions.getUserId().isEmpty()) {
            if (!conditions.getUserId().contains(notification.getUserId())) return false;
        }
        if (conditions.getHourRange() != null && !conditions.getHourRange().isEmpty()) {
            if (!isHourInRange(currentHour, conditions.getHourRange())) return false;
        }

        return true;
    }

    public RuleResult evaluate(Notification notification) {
        List<Rule> rules = ruleRepository.findByIsActiveTrueOrderByPriorityDesc();

        for (Rule rule : rules) {
            if (matchesCondition(notification, rule.getConditions())) {
                return new RuleResult(true, rule.getAction(), rule.getName(), rule.getId());
            }
        }

        return new RuleResult(false, null, null, null);
    }

    public static class RuleResult {
        private final boolean matched;
        private final String action;
        private final String ruleName;
        private final String ruleId;

        public RuleResult(boolean matched, String action, String ruleName, String ruleId) {
            this.matched = matched;
            this.action = action;
            this.ruleName = ruleName;
            this.ruleId = ruleId;
        }

        public boolean isMatched() { return matched; }
        public String getAction() { return action; }
        public String getRuleName() { return ruleName; }
        public String getRuleId() { return ruleId; }
    }
}