package com.farm.model;

import java.time.LocalDateTime;

public class Alert {
    private int alertId;
    private String message;
    private Severity severity;
    private LocalDateTime createdAt;
    private boolean acknowledged;

    public Alert(int alertId, String message, Severity severity) {
        this.alertId = alertId;
        this.message = message;
        this.severity = severity;
        this.createdAt = LocalDateTime.now();
        this.acknowledged = false;
    }

    public void acknowledge() {
        this.acknowledged = true;
    }

    public int getAlertId() { return alertId; }
    public String getMessage() { return message; }
    public Severity getSeverity() { return severity; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isAcknowledged() { return acknowledged; }
}
