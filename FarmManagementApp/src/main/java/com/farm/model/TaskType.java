package com.farm.model;

public enum TaskType {
    BIOSECURITY("Biosecurity"),
    FEEDING("Feeding"),
    AUTO_ORDER("Auto-Order"),
    MEDICAL("Medical"),
    MAINTENANCE("Maintenance");

    private final String displayName;

    TaskType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
