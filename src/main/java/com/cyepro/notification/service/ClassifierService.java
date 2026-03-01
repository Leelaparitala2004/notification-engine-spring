package com.cyepro.notification.service;

import com.cyepro.notification.dto.ClassificationResponse;
import com.cyepro.notification.dto.NotificationRequest;
import com.cyepro.notification.model.Decision;
import com.cyepro.notification.model.Notification;
import com.cyepro.notification.repository.DecisionRepository;
import com.cyepro.notification.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ClassifierService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private DecisionRepository decisionRepository;

    @Autowired
    private DeduplicationService dedupService;

    @Autowired
    private FatigueService fatigueService;

    @Autowired
    private RuleEngineService ruleEngineService;

    @Autowired
    private GroqScorerService groqScorerService;

    private LocalDateTime getScheduledTime() {
        int hour = LocalDateTime.now().getHour();
        LocalDateTime now = LocalDateTime.now();
        if (hour < 9) {
            return now.toLocalDate().atTime(9, 0);
        } else if (hour < 15) {
            return now.toLocalDate().atTime(15, 0);
        } else {
            return now.toLocalDate().plusDays(1).atTime(9, 0);
        }
    }

    private ClassificationResponse fallbackScore(Notification notification) {
        List<String> urgentTypes = List.of("security_alert", "payment", "system");
        List<String> laterTypes = List.of("order_shipped", "order_delivered", "message", "update");
        List<String> neverTypes = List.of("promo", "marketing");

        if (urgentTypes.contains(notification.getEventType()) || "critical".equals(notification.getPriorityHint())) {
            return buildResponse(notification, "now", 0.75,
                    "[Fallback] Critical event type or priority", "fallback", null);
        }
        if (neverTypes.contains(notification.getEventType()) && "low".equals(notification.getPriorityHint())) {
            return buildResponse(notification, "never", 0.70,
                    "[Fallback] Low-priority promotional content", "fallback", null);
        }
        if (laterTypes.contains(notification.getEventType())) {
            return buildResponse(notification, "later", 0.65,
                    "[Fallback] Informational event, defer delivery", "fallback", getScheduledTime());
        }
        return buildResponse(notification, "later", 0.50,
                "[Fallback] Default defer", "fallback", getScheduledTime());
    }

    private ClassificationResponse buildResponse(Notification notification, String decision,
                                                 double confidence, String reason, String mode,
                                                 LocalDateTime scheduledAt) {
        return ClassificationResponse.builder()
                .eventId(notification.getEventId())
                .userId(notification.getUserId())
                .decision(decision)
                .reason(reason)
                .confidence(confidence)
                .scheduledAt(scheduledAt)
                .processingMode(mode)
                .pipelineStages(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .build();
    }

    public ClassificationResponse classify(NotificationRequest request) {
        String eventId = request.getEventId() != null ? request.getEventId() : UUID.randomUUID().toString();
        List<ClassificationResponse.PipelineStageDto> pipelineStages = new ArrayList<>();

        // Create notification entity
        Notification notification = new Notification();
        notification.setEventId(eventId);
        notification.setUserId(request.getUserId());
        notification.setEventType(request.getEventType());
        notification.setMessage(request.getMessage());
        notification.setPriorityHint(request.getPriorityHint());
        notification.setChannel(request.getChannel());
        notification.setSource(request.getSource());
        notification.setDedupeKey(request.getDedupeKey());
        notification.setExpiresAt(request.getExpiresAt());
        notification.setMetadata(request.getMetadata());
        notification.setCreatedAt(LocalDateTime.now());

        // Stage 1: Expiry Check
        if (notification.getExpiresAt() != null && LocalDateTime.now().isAfter(notification.getExpiresAt())) {
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("expiry_check", "never", "Notification expired"));
            return saveAndReturn(notification, "never", "Notification has expired", 1.0,
                    "rule_based", "expired", null, pipelineStages);
        }
        pipelineStages.add(new ClassificationResponse.PipelineStageDto("expiry_check", "pass", "Not expired"));

        // Stage 2: Dedup Check
        DeduplicationService.DedupResult dedupResult = dedupService.check(notification);
        if (dedupResult.isDuplicate()) {
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("dedup_check", "never", dedupResult.getReason()));
            return saveAndReturn(notification, "never", "Duplicate notification (" + dedupResult.getReason() + ")",
                    1.0, "rule_based", "duplicate", null, pipelineStages);
        }
        pipelineStages.add(new ClassificationResponse.PipelineStageDto("dedup_check", "pass", "No duplicate found"));

        // Stage 3: Rule Engine
        RuleEngineService.RuleResult ruleResult = ruleEngineService.evaluate(notification);
        if (ruleResult.isMatched()) {
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("rule_engine", ruleResult.getAction(),
                    "Rule: " + ruleResult.getRuleName()));
            LocalDateTime scheduledAt = "later".equals(ruleResult.getAction()) ? getScheduledTime() : null;
            dedupService.register(notification);
            if (!"never".equals(ruleResult.getAction())) {
                fatigueService.register(notification);
            }
            return saveAndReturn(notification, ruleResult.getAction(),
                    "Rule matched: \"" + ruleResult.getRuleName() + "\"", 0.95, "rule_based",
                    "never".equals(ruleResult.getAction()) ? "rule" : null, scheduledAt, pipelineStages);
        }
        pipelineStages.add(new ClassificationResponse.PipelineStageDto("rule_engine", "pass", "No rule matched"));

        // Stage 4: Fatigue Check
        FatigueService.FatigueResult fatigueResult = fatigueService.check(notification);
        if (fatigueResult.isLimited()) {
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("fatigue_check", "later", fatigueResult.getReason()));
            LocalDateTime scheduledAt = getScheduledTime();
            return saveAndReturn(notification, "later",
                    "Alert fatigue limit reached (" + fatigueResult.getReason() + "). Deferred, not dropped.",
                    0.90, "rule_based", "rate_limit", scheduledAt, pipelineStages);
        }
        pipelineStages.add(new ClassificationResponse.PipelineStageDto("fatigue_check", "pass", "Within limits"));

        // Stage 5: Groq AI Scoring
        GroqScorerService.GroqResult aiResult = groqScorerService.score(notification);
        ClassificationResponse finalResponse;

        if (aiResult.isSuccess()) {
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("groq_ai", aiResult.getDecision(),
                    "Confidence: " + String.format("%.2f", aiResult.getConfidence())));
            LocalDateTime scheduledAt = "later".equals(aiResult.getDecision()) ? getScheduledTime() : null;
            finalResponse = saveAndReturn(notification, aiResult.getDecision(),
                    "Groq AI: " + aiResult.getReason(), aiResult.getConfidence(), "groq_ai",
                    "never".equals(aiResult.getDecision()) ? "ai_decision" : null, scheduledAt, pipelineStages);
        } else {
            // Stage 6: Fallback
            finalResponse = fallbackScore(notification);
            pipelineStages.add(new ClassificationResponse.PipelineStageDto("fallback", finalResponse.getDecision(),
                    "Groq failed: " + aiResult.getReason()));
            finalResponse.setPipelineStages(pipelineStages);
        }

        dedupService.register(notification);
        if (!"never".equals(finalResponse.getDecision())) {
            fatigueService.register(notification);
        }

        return finalResponse;
    }

    private ClassificationResponse saveAndReturn(Notification notification, String decision, String reason,
                                                 double confidence, String mode, String suppressionReason,
                                                 LocalDateTime scheduledAt,
                                                 List<ClassificationResponse.PipelineStageDto> pipelineStages) {
        // Save notification
        notificationRepository.save(notification);

        // Create and save decision
        Decision decisionEntity = new Decision();
        decisionEntity.setEventId(notification.getEventId());
        decisionEntity.setUserId(notification.getUserId());
        decisionEntity.setDecision(decision);
        decisionEntity.setReason(reason);
        decisionEntity.setConfidence(confidence);
        decisionEntity.setScheduledAt(scheduledAt);
        decisionEntity.setProcessingMode(mode);
        decisionEntity.setSuppressionReason(suppressionReason);
        decisionEntity.setCreatedAt(LocalDateTime.now());

        // Convert pipeline stages
        List<Decision.PipelineStage> stages = new ArrayList<>();
        for (ClassificationResponse.PipelineStageDto stage : pipelineStages) {
            Decision.PipelineStage ds = new Decision.PipelineStage();
            ds.setStage(stage.getStage());
            ds.setResult(stage.getResult());
            ds.setDetail(stage.getDetail());
            stages.add(ds);
        }
        decisionEntity.setPipelineStages(stages);

        decisionRepository.save(decisionEntity);

        return ClassificationResponse.builder()
                .eventId(notification.getEventId())
                .userId(notification.getUserId())
                .decision(decision)
                .reason(reason)
                .confidence(confidence)
                .scheduledAt(scheduledAt)
                .processingMode(mode)
                .pipelineStages(pipelineStages)
                .createdAt(decisionEntity.getCreatedAt())
                .build();
    }
}