package com.farm.model;

public class Protocol {
    private String protocolName;
    private DiagnosisType targetDiagnosis;
    private InventoryItem defaultMed;
    private double dosageMl;
    private int frequencyHours;
    private int durationDays;
    private boolean autoQuarantine;

    public Protocol(String protocolName, DiagnosisType targetDiagnosis, InventoryItem defaultMed,
                    double dosageMl, int frequencyHours, int durationDays, boolean autoQuarantine) {
        if (!Double.isFinite(dosageMl) || dosageMl <= 0) {
            throw new IllegalArgumentException("Protocol dosage must be a finite positive number.");
        }
        if (frequencyHours <= 0 || durationDays <= 0) {
            throw new IllegalArgumentException("Protocol frequency and duration must be positive.");
        }
        if (durationDays > 3650) {
            throw new IllegalArgumentException("Protocol duration cannot exceed 10 years.");
        }
        if (defaultMed != null && defaultMed.getUnit() != UnitType.ML) {
            throw new IllegalArgumentException("Protocol medication inventory must use milliliters.");
        }
        this.protocolName = protocolName;
        this.targetDiagnosis = targetDiagnosis;
        this.defaultMed = defaultMed;
        this.dosageMl = dosageMl;
        this.frequencyHours = frequencyHours;
        this.durationDays = durationDays;
        this.autoQuarantine = autoQuarantine;
    }

    public boolean matchesCondition(DiagnosisType d) {
        return d != null && d == this.targetDiagnosis;
    }

    public double getTotalCourseDosage() {
        long durationHours = (long) durationDays * 24;
        long applications = Math.max(1, (durationHours + frequencyHours - 1) / frequencyHours);
        double total = applications * dosageMl;
        if (!Double.isFinite(total)) {
            throw new IllegalStateException("Total course dosage exceeds the supported range.");
        }
        return total;
    }

    public String getProtocolName() { return protocolName; }
    public DiagnosisType getTargetDiagnosis() { return targetDiagnosis; }
    public InventoryItem getDefaultMed() { return defaultMed; }
    public void setDefaultMed(InventoryItem defaultMed) { this.defaultMed = defaultMed; }
    public double getDosageMl() { return dosageMl; }
    public int getFrequencyHours() { return frequencyHours; }
    public int getDurationDays() { return durationDays; }
    public boolean isAutoQuarantine() { return autoQuarantine; }

    @Override
    public String toString() {
        return protocolName;
    }
}
