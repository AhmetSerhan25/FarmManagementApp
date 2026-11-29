package com.farm.model;

public enum Species {
    CATTLE("Cattle"),
    SHEEP("Sheep"),
    POULTRY("Poultry");

    private final String displayName;

    Species(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
