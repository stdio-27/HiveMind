package com.agenticsre.swarm.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alert {
    private String id;
    private String source;
    private String severity;
    private String title;
    private String description;
    private String errorCode;
    private String service;
    private String host;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;
    private AlertStatus status;
    
    public enum AlertStatus {
        RECEIVED,
        PROCESSING,
        CLASSIFIED,
        INVESTIGATING,
        DIAGNOSED,
        REMEDIATION_PROPOSED,
        GUARDRAILS_CHECKED,
        PENDING_APPROVAL,
        APPROVED,
        REJECTED,
        COMPLETED,
        FAILED
    }
}
