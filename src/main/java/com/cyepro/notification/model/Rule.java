package com.cyepro.notification.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Document(collection = "rules")
public class Rule {
    @Id
    private String id;

    private String name;
    private String description;
    private Conditions conditions;
    private String action; // now, later, never

    @Indexed
    private Integer priority = 50;

    private Boolean isActive = true;
    private LocalDateTime createdAt;

    @Data
    public static class Conditions {
        private List<String> eventType;
        private List<String> source;
        private List<String> channel;
        private List<String> priorityHint;
        private List<Integer> hourRange; // [start, end]
        private List<String> userId;
    }
}