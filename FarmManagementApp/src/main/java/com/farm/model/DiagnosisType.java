package com.farm.model;

public enum DiagnosisType {
    NO_ISSUE("No Issue"),
    RESPIRATORY("Respiratory"),
    DIARRHEA("Diarrhea"),
    LAMENESS("Lameness"),
    BLOAT("Bloat"),
    FEVER("Fever"),
    WOUND("Wound"),
    LETHARGY("Lethargy");

    private final String displayName;

    DiagnosisType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
