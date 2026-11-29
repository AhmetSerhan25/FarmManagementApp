package com.farm.model;

public enum UnitType {
    KG("kg"),
    L("L"),
    ML("ml"),
    PCS("pcs");

    private final String symbol;

    UnitType(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    @Override
    public String toString() {
        return symbol;
    }
}
