package com.farm.model;

public enum Sex {
    MALE("Male"),
    FEMALE("Female");

    private final String displayName;

    Sex(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
