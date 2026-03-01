package com.cyepro.notification.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Map;

@Data
public class NotificationRequest {
    private String eventId;

    @NotBlank(message = "User ID is required")
    private String userId;

    @NotBlank(message = "Event type is required")
    private String eventType;

    @NotBlank(message = "Message is required")
    private String message;

    private String priorityHint = "medium";

    @NotBlank(message = "Channel is required")
    private String channel;

    private String source = "unknown";
    private String dedupeKey;
    private LocalDateTime expiresAt;
    private Map<String, Object> metadata;
}