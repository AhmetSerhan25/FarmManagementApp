package com.farm.model;

public enum Purpose {
    MEAT("Meat"),
    DAIRY("Dairy"),
    BREEDING("Breeding");

    private final String displayName;

    Purpose(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
