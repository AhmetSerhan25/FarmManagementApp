package com.farm.model;

import java.time.LocalDate;

public class Animal {
    private String tagId;
    private Species species;
    private String breed;
    private Sex sex;
    private LocalDate dateOfBirth;
    private double weightKg;
    private double targetWeightKg;
    private Purpose purpose;
    private AnimalStatus status;

    private transient Zone currentZone;
    private String currentZoneName;

    private double dailyFeedKg;
    private double dailyWaterL;
    private DiagnosisType activeHealthIssue;

    public Animal(String tagId, Species species, String breed, Sex sex, LocalDate dateOfBirth,
                  double weightKg, double targetWeightKg, Purpose purpose, Zone initialZone) {
        this.tagId = tagId;
        this.species = species;
        this.breed = breed;
        this.sex = sex;
        this.dateOfBirth = dateOfBirth;
        this.weightKg = weightKg;
        this.targetWeightKg = targetWeightKg;
        this.purpose = purpose;
        this.activeHealthIssue = DiagnosisType.NO_ISSUE;
        this.status = resolveInitialStatus();

        if (initialZone != null) {
            this.dailyFeedKg = initialZone.getFeedPerHeadKg();
            this.dailyWaterL = initialZone.getWaterPerHeadL();
            moveToZone(initialZone);
        }
        updateWeight(weightKg);
    }

    private AnimalStatus resolveInitialStatus() {
        if (purpose == Purpose.DAIRY) return AnimalStatus.LACTATING;
        if (purpose == Purpose.MEAT) return AnimalStatus.FEEDING;
        return AnimalStatus.NORMAL;
    }

    public void updateWeight(double w) {
        if (!Double.isFinite(w) || w <= 0) {
            throw new IllegalArgumentException("Weight must be a finite positive number.");
        }
        this.weightKg = w;
        refreshStatus();
    }

    private void refreshStatus() {
        if (purpose == Purpose.MEAT) {
            status = targetWeightKg > 0 && weightKg >= targetWeightKg
                    ? AnimalStatus.MARKET_READY : AnimalStatus.FEEDING;
        } else {
            status = resolveInitialStatus();
        }
    }

    public boolean moveToZone(Zone z) {
        if (z == null) return false;
        if (currentZone == z && z.getAnimals().contains(this)) return true;
        if (!z.canAcceptAnimal(this)) return false;
        if (this.currentZone != null && this.currentZone != z) {
            this.currentZone.removeAnimal(this);
        }
        if (z.addAnimal(this)) {
            this.currentZone = z;
            this.currentZoneName = z.getName();
            return true;
        }
        return false;
    }

    void setCurrentZoneInternal(Zone z) {
        this.currentZone = z;
        this.currentZoneName = (z != null) ? z.getName() : null;
    }

    public boolean isQuarantined() {
        return currentZone != null && currentZone.isQuarantine();
    }

    public String getTagId() { return tagId; }
    public Species getSpecies() { return species; }
    public String getBreed() { return breed; }
    public String getSpeciesAndBreed() { return species + " / " + breed; }
    public Sex getSex() { return sex; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public double getWeightKg() { return weightKg; }
    public double getTargetWeightKg() { return targetWeightKg; }
    public void setTargetWeightKg(double targetWeightKg) {
        if (!Double.isFinite(targetWeightKg) || targetWeightKg < 0) {
            throw new IllegalArgumentException("Target weight must be a finite non-negative number.");
        }
        this.targetWeightKg = targetWeightKg;
        refreshStatus();
    }
    public Purpose getPurpose() { return purpose; }
    public AnimalStatus getStatus() { return status; }
    public void setStatus(AnimalStatus status) { this.status = status; }
    public Zone getCurrentZone() { return currentZone; }
    public String getCurrentZoneName() { return currentZone != null ? currentZone.getName() : currentZoneName; }
    public double getDailyFeedKg() { return dailyFeedKg; }
    public void setDailyFeedKg(double dailyFeedKg) {
        requireFiniteNonNegative(dailyFeedKg, "Daily feed");
        this.dailyFeedKg = dailyFeedKg;
    }
    public double getDailyWaterL() { return dailyWaterL; }
    public void setDailyWaterL(double dailyWaterL) {
        requireFiniteNonNegative(dailyWaterL, "Daily water");
        this.dailyWaterL = dailyWaterL;
    }
    public DiagnosisType getActiveHealthIssue() { return activeHealthIssue; }
    public void setActiveHealthIssue(DiagnosisType activeHealthIssue) { this.activeHealthIssue = activeHealthIssue; }

    private static void requireFiniteNonNegative(double value, String field) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(field + " must be a finite non-negative number.");
        }
    }

    @Override
    public String toString() {
        return tagId + " (" + getSpeciesAndBreed() + ")";
    }
}
