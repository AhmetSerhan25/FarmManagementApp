package com.farm.model;

import java.time.LocalDate;

public class Treatment {
    private Animal animal;
    private DiagnosisType diagnosis;
    private HealthStatus healthStatus;
    private InventoryItem assignedMed;
    private double dosageMl;
    private boolean quarantined;
    private LocalDate date;
    private boolean executed;

    public Treatment(Animal animal, DiagnosisType diagnosis, HealthStatus healthStatus,
                     InventoryItem assignedMed, double dosageMl, boolean quarantined, LocalDate date) {
        this.animal = animal;
        this.diagnosis = diagnosis;
        this.healthStatus = healthStatus;
        this.assignedMed = assignedMed;
        this.dosageMl = dosageMl;
        this.quarantined = quarantined;
        this.date = (date != null) ? date : LocalDate.now();
        this.executed = false;
    }

    public void applyProtocol(Protocol p) {
        if (p == null) return;
        this.assignedMed = p.getDefaultMed();
        this.dosageMl = p.getDosageMl();
        if (p.isAutoQuarantine()) {
            this.quarantined = true;
        }
    }

    public void executeTreatment() {
        if (executed) return;
        if (!Double.isFinite(dosageMl) || dosageMl < 0) {
            throw new IllegalArgumentException("Dosage must be a finite non-negative number.");
        }
        if (assignedMed != null && assignedMed.getUnit() != UnitType.ML) {
            throw new IllegalArgumentException("Treatment medication stock must be measured in milliliters.");
        }
        if (assignedMed != null && dosageMl <= 0) {
            throw new IllegalArgumentException("A positive dosage is required when medication is selected.");
        }
        if (assignedMed != null && dosageMl > 0) {
            if (assignedMed.getInStock() < dosageMl) {
                throw new IllegalStateException("Insufficient medication stock for this treatment.");
            }
            assignedMed.adjustStock(dosageMl, false);
        }
        if (animal != null && diagnosis != null) {
            animal.setActiveHealthIssue(diagnosis);
        }
        this.executed = true;
    }

    public Animal getAnimal() { return animal; }
    public void setAnimal(Animal animal) { this.animal = animal; }
    public DiagnosisType getDiagnosis() { return diagnosis; }
    public HealthStatus getHealthStatus() { return healthStatus; }
    public InventoryItem getAssignedMed() { return assignedMed; }
    public void setAssignedMed(InventoryItem assignedMed) { this.assignedMed = assignedMed; }
    public double getDosageMl() { return dosageMl; }
    public boolean isQuarantined() { return quarantined; }
    public void setQuarantined(boolean quarantined) { this.quarantined = quarantined; }
    public LocalDate getDate() { return date; }
    public boolean isExecuted() { return executed; }
}
