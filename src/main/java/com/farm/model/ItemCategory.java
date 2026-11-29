package com.farm.model;

public enum ItemCategory {
    FEED("Feed"),
    MEDICATION("Medication"),
    FUEL("Fuel");

    private final String displayName;

    ItemCategory(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
