package com.farm.model;

public enum HealthStatus {
    HEALTHY("Healthy"),
    ILLNESS("Illness"),
    INJURY("Injury"),
    CRITICAL("Critical");

    private final String displayName;

    HealthStatus(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
