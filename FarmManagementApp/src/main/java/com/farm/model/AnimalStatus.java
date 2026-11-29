package com.farm.model;

public enum AnimalStatus {
    MARKET_READY("Market Ready"),
    FEEDING("Feeding"),
    LACTATING("Lactating"),
    NORMAL("Normal");

    private final String displayName;

    AnimalStatus(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
