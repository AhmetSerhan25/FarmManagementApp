package com.farm.model;

import java.util.ArrayList;
import java.util.List;

public class Zone {
    private String name;
    private Species animalType;
    private ZoneKind kind;
    private int capacity;
    private double feedPerHeadKg;
    private double waterPerHeadL;
    private InventoryItem feedItem;
    private boolean quarantine;

    // Transient to prevent duplicate Animal instances and circular refs in Gson; rebuilt in FarmData.rebuildReferences()
    private transient List<Animal> animals;

    public Zone(String name, Species animalType, ZoneKind kind, int capacity,
                double feedPerHeadKg, double waterPerHeadL, InventoryItem feedItem, boolean quarantine) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Zone capacity must be greater than zero.");
        }
        requireFiniteNonNegative(feedPerHeadKg, "Feed per head");
        requireFiniteNonNegative(waterPerHeadL, "Water per head");
        this.name = name;
        this.animalType = animalType;
        this.kind = kind;
        this.capacity = capacity;
        this.feedPerHeadKg = feedPerHeadKg;
        this.waterPerHeadL = waterPerHeadL;
        this.feedItem = feedItem;
        this.quarantine = quarantine;
        this.animals = new ArrayList<>();
    }

    public List<Animal> getAnimals() {
        if (animals == null) {
            animals = new ArrayList<>();
        }
        return animals;
    }

    public boolean addAnimal(Animal a) {
        List<Animal> list = getAnimals();
        if (!canAcceptAnimal(a)) {
            return false;
        }
        if (!list.contains(a)) {
            list.add(a);
            a.setCurrentZoneInternal(this);
        }
        return true;
    }

    public boolean canAcceptAnimal(Animal animal) {
        return animal != null
                && animal.getSpecies() == animalType
                && (getAnimals().contains(animal) || getAnimals().size() < capacity);
    }

    public void removeAnimal(Animal a) {
        if (a != null) {
            getAnimals().remove(a);
        }
    }

    public double getDailyFeedTotal() {
        List<Animal> list = getAnimals();
        if (list.isEmpty()) return 0.0;
        double total = 0.0;
        for (Animal a : list) {
            total += (a.getDailyFeedKg() > 0) ? a.getDailyFeedKg() : feedPerHeadKg;
        }
        return total;
    }

    public double getAverageDailyFeed() {
        List<Animal> list = getAnimals();
        if (list.isEmpty()) return feedPerHeadKg;
        return getDailyFeedTotal() / list.size();
    }

    public double getAverageDailyWater() {
        List<Animal> list = getAnimals();
        if (list.isEmpty()) return waterPerHeadL;
        double total = 0.0;
        for (Animal a : list) {
            total += (a.getDailyWaterL() > 0) ? a.getDailyWaterL() : waterPerHeadL;
        }
        return total / list.size();
    }

    public boolean isQuarantine() { return quarantine; }
    public void setQuarantine(boolean quarantine) { this.quarantine = quarantine; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Species getAnimalType() { return animalType; }
    public ZoneKind getKind() { return kind; }
    public int getCapacity() { return capacity; }
    public double getFeedPerHeadKg() { return feedPerHeadKg; }
    public void setFeedPerHeadKg(double feedPerHeadKg) {
        requireFiniteNonNegative(feedPerHeadKg, "Feed per head");
        this.feedPerHeadKg = feedPerHeadKg;
    }
    public double getWaterPerHeadL() { return waterPerHeadL; }
    public void setWaterPerHeadL(double waterPerHeadL) {
        requireFiniteNonNegative(waterPerHeadL, "Water per head");
        this.waterPerHeadL = waterPerHeadL;
    }
    public InventoryItem getFeedItem() { return feedItem; }
    public void setFeedItem(InventoryItem feedItem) { this.feedItem = feedItem; }
    public int getHeadcount() { return getAnimals().size(); }

    private static void requireFiniteNonNegative(double value, String field) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(field + " must be a finite non-negative number.");
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
