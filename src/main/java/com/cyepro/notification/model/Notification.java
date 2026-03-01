package com.cyepro.notification.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;

    @Indexed(unique = true)
    private String eventId;

    @Indexed
    private String userId;

    private String eventType;
    private String message;
    private String priorityHint;
    private String channel;
    private String source;
    private String dedupeKey;
    private LocalDateTime expiresAt;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
}