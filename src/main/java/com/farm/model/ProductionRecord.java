package com.farm.model;

import java.time.LocalDate;

public class ProductionRecord {
    private LocalDate date;
    private ProductionType type;
    private double quantity;
    private UnitType unit;
    private String notes;
    private String recordedBy;

    public ProductionRecord(LocalDate date, ProductionType type, double quantity, UnitType unit,
                            String notes, String recordedBy) {
        if (date == null || type == null || unit == null || !Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("Date, output type, unit, and a positive finite quantity are required.");
        }
        if ((type == ProductionType.MILK && unit != UnitType.L)
                || (type == ProductionType.EGGS && unit != UnitType.PCS)) {
            throw new IllegalArgumentException("Milk must be measured in liters and eggs in pieces.");
        }
        this.date = date;
        this.type = type;
        this.quantity = quantity;
        this.unit = unit;
        this.notes = notes == null ? "" : notes.trim();
        this.recordedBy = recordedBy;
    }

    public LocalDate getDate() { return date; }
    public ProductionType getType() { return type; }
    public double getQuantity() { return quantity; }
    public UnitType getUnit() { return unit; }
    public String getNotes() { return notes; }
    public String getRecordedBy() { return recordedBy; }
}
