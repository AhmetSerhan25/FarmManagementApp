package com.farm.model;

public enum TransactionStatus {
    COMPLETED("Completed"),
    PENDING("Pending");

    private final String displayName;

    TransactionStatus(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
