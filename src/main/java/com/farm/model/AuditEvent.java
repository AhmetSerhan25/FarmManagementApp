package com.farm.model;

import java.time.LocalDateTime;

public class AuditEvent {
    private LocalDateTime occurredAt;
    private String actorUserId;
    private String actorName;
    private String action;
    private String entityType;
    private String entityId;
    private String details;

    public AuditEvent(LocalDateTime occurredAt, String actorUserId, String actorName,
                      String action, String entityType, String entityId, String details) {
        this.occurredAt = occurredAt;
        this.actorUserId = actorUserId;
        this.actorName = actorName;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
    }

    public LocalDateTime getOccurredAt() { return occurredAt; }
    public String getActorUserId() { return actorUserId; }
    public String getActorName() { return actorName; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getDetails() { return details; }
}
