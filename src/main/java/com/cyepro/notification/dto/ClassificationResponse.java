package com.cyepro.notification.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassificationResponse {
    private String eventId;
    private String userId;
    private String decision;
    private String reason;
    private Double confidence;
    private LocalDateTime scheduledAt;
    private String processingMode;
    private List<PipelineStageDto> pipelineStages;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PipelineStageDto {
        private String stage;
        private String result;
        private String detail;
    }
}