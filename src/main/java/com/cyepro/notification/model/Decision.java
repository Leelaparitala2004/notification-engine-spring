package com.cyepro.notification.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Document(collection = "decisions")
public class Decision {
    @Id
    private String id;

    @Indexed(unique = true)
    private String eventId;

    @Indexed
    private String userId;

    private String decision; // now, later, never
    private String reason;
    private Double confidence;
    private LocalDateTime scheduledAt;
    private String processingMode; // groq_ai, rule_based, fallback
    private String suppressionReason;
    private List<PipelineStage> pipelineStages;
    private LocalDateTime createdAt;

    @Data
    public static class PipelineStage {
        private String stage;
        private String result;
        private String detail;
    }
}