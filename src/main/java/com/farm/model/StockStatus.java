package com.farm.model;

public enum StockStatus {
    NORMAL("Normal"),
    LOW_STOCK("Low Stock"),
    CRITICAL("Critical");

    private final String displayName;

    StockStatus(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
