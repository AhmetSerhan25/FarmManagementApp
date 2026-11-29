package com.farm.model;

public enum DutyType {
    ROUTINE_SUPERVISION("Routine Supervision & Medical Care"),
    FEEDING("Feeding & Rations"),
    BIOSECURITY("Biosecurity & Vaccination"),
    MAINTENANCE("Equipment Maintenance"),
    CLEANING("Barn & Coop Sanitation");

    private final String displayName;

    DutyType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
