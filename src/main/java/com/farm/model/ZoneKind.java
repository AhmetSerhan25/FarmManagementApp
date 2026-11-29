package com.farm.model;

public enum ZoneKind {
    BARN("Barn"),
    PADDOCK("Paddock"),
    COOP("Coop");

    private final String displayName;

    ZoneKind(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
