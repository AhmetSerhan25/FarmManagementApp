package com.farm.model;

public class InventoryItem {
    private String itemName;
    private ItemCategory category;
    private UnitType unit;
    private double inStock;
    private double threshold;
    private StockStatus status;

    public InventoryItem(String itemName, ItemCategory category, UnitType unit, double inStock, double threshold) {
        if (itemName == null || itemName.isBlank() || category == null || unit == null) {
            throw new IllegalArgumentException("Item name, category, and unit are required.");
        }
        requireFiniteNonNegative(inStock, "Initial stock");
        requireFiniteNonNegative(threshold, "Stock threshold");
        this.itemName = itemName;
        this.category = category;
        this.unit = unit;
        this.inStock = inStock;
        this.threshold = threshold;
        recalculateStatus();
    }

    public void adjustStock(double qty, boolean isAdd) {
        requireFiniteNonNegative(qty, "Stock adjustment");
        if (isAdd) {
            if (!Double.isFinite(inStock + qty)) {
                throw new IllegalArgumentException("The resulting stock is out of range.");
            }
            this.inStock += qty;
        } else {
            this.inStock = Math.max(0, this.inStock - qty);
        }
        recalculateStatus();
    }

    public StockStatus recalculateStatus() {
        if (inStock <= threshold * 0.5) {
            this.status = StockStatus.CRITICAL;
        } else if (inStock <= threshold) {
            this.status = StockStatus.LOW_STOCK;
        } else {
            this.status = StockStatus.NORMAL;
        }
        return this.status;
    }

    public boolean isBelowThreshold() {
        return inStock <= threshold;
    }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public ItemCategory getCategory() { return category; }
    public void setCategory(ItemCategory category) { this.category = category; }
    public UnitType getUnit() { return unit; }
    public void setUnit(UnitType unit) { this.unit = unit; }
    public double getInStock() { return inStock; }
    public double getThreshold() { return threshold; }
    public void setThreshold(double threshold) {
        requireFiniteNonNegative(threshold, "Stock threshold");
        this.threshold = threshold;
        recalculateStatus();
    }
    public StockStatus getStatus() { return status; }

    public String getFormattedStock() {
        return String.format("%,.0f %s", inStock, unit.getSymbol());
    }

    public String getFormattedThreshold() {
        return String.format("%,.0f %s", threshold, unit.getSymbol());
    }

    private static void requireFiniteNonNegative(double value, String field) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(field + " must be a finite non-negative number.");
        }
    }

    @Override
    public String toString() {
        return itemName + " (" + getFormattedStock() + ")";
    }
}
