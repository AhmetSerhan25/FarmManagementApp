package com.farm.model;

public enum TxCategory {
    LIVESTOCK_SOLD("Livestock Sold"),
    MILK_SOLD("Milk Sold"),
    EGG_POULTRY_SALES("Egg & Poultry Sales"),
    OTHER_FARM_YIELD("Other Farm Yield"),
    STOCK_PURCHASE("Stock Purchase"),
    MEDS_VACCINES("Meds & Vaccines"),
    LIVESTOCK_BOUGHT("Livestock Bought"),
    EQUIPMENT_FUEL("Equipment & Fuel");

    private final String displayName;

    TxCategory(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
