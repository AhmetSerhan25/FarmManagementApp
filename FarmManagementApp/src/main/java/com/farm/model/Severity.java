package com.farm.model;

public enum Severity {
    INFO("Info"),
    WARNING("Warning"),
    CRITICAL("Critical");

    private final String displayName;

    Severity(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
