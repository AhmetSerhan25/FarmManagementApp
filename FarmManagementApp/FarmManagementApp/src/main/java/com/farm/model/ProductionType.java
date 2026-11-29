package com.farm.model;

public enum ProductionType {
    MILK("Milk"),
    EGGS("Eggs"),
    OTHER("Other");

    private final String displayName;

    ProductionType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
