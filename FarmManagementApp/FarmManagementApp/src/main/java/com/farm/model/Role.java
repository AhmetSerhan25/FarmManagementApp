package com.farm.model;

public enum Role {
    ADMIN("Admin"),
    VETERINARIAN("Veterinarian"),
    CATTLE_HANDLER("Cattle Handler"),
    COOP_WORKER("Coop Worker");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
