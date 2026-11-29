package com.farm.ui;

import javafx.scene.control.Alert;
import javafx.stage.Window;

public final class InputValidation {
    private InputValidation() {
    }

    public static double parseNonNegativeDouble(String value, String fieldName) {
        double parsed = parseFiniteDouble(value, fieldName);
        if (parsed < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        return parsed;
    }

    public static double parsePositiveDouble(String value, String fieldName) {
        double parsed = parseFiniteDouble(value, fieldName);
        if (parsed <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return parsed;
    }

    public static int parsePositiveInteger(String value, String fieldName) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(fieldName + " must be greater than zero.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.", e);
        }
    }

    public static void showError(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle("Invalid Input");
        alert.setHeaderText("Please correct the entered values.");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static double parseFiniteDouble(String value, String fieldName) {
        try {
            double parsed = Double.parseDouble(value.trim());
            if (!Double.isFinite(parsed)) {
                throw new IllegalArgumentException(fieldName + " must be a finite number.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number.", e);
        }
    }
}
