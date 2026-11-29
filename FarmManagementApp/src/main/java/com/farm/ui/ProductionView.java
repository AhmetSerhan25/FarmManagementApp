package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ProductionView extends VBox {
    private final AppContext ctx;
    private final javafx.collections.ObservableList<ProductionRecord> records = FXCollections.observableArrayList();
    private final javafx.collections.ObservableList<FeedIssueRecord> feedIssues = FXCollections.observableArrayList();
    private Label summary;

    public ProductionView(AppContext ctx) {
        this.ctx = ctx;
        if (ctx.getCurrentUser() == null
                || !ctx.getCurrentUser().getAllowedScreens().contains("Production")) {
            throw new SecurityException("Production access is not available for this account.");
        }
        setSpacing(16);
        records.setAll(ctx.getFarmData().getProductionRecords());
        feedIssues.setAll(ctx.getFarmData().getFeedIssueRecords());
        buildUI();
        refreshSummary();
    }

    private void buildUI() {
        Label title = new Label("PRODUCTION & FEED CONSUMPTION");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Record physical output separately from sales and planned rations.");
        subtitle.getStyleClass().add("page-subtitle");
        summary = new Label();
        summary.getStyleClass().add("page-subtitle");

        Button addBtn = new Button("+ Record Production");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openProductionForm());

        TableView<ProductionRecord> table = new TableView<>(records);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        TableColumn<ProductionRecord, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDate().format(formatter)));
        TableColumn<ProductionRecord, String> typeCol = new TableColumn<>("Output");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getType().toString()));
        TableColumn<ProductionRecord, String> amountCol = new TableColumn<>("Quantity");
        amountCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format(Locale.ROOT, "%,.2f %s", d.getValue().getQuantity(), d.getValue().getUnit().getSymbol())));
        TableColumn<ProductionRecord, String> notesCol = new TableColumn<>("Notes");
        notesCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNotes()));
        TableColumn<ProductionRecord, String> userCol = new TableColumn<>("Recorded By");
        userCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRecordedBy()));
        table.getColumns().addAll(dateCol, typeCol, amountCol, notesCol, userCol);

        Label feedTitle = new Label("ACTUAL FEED ISSUES");
        feedTitle.getStyleClass().add("section-title");
        TableView<FeedIssueRecord> feedTable = new TableView<>(feedIssues);
        feedTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        feedTable.setPrefHeight(190);
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        TableColumn<FeedIssueRecord, String> issueDateCol = new TableColumn<>("Issued At");
        issueDateCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIssuedAt().format(timeFormatter)));
        TableColumn<FeedIssueRecord, String> zoneCol = new TableColumn<>("Zone");
        zoneCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getZoneName()));
        TableColumn<FeedIssueRecord, String> itemCol = new TableColumn<>("Feed Item");
        itemCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        TableColumn<FeedIssueRecord, String> quantityCol = new TableColumn<>("Quantity");
        quantityCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format(Locale.ROOT, "%,.2f %s", d.getValue().getQuantity(), d.getValue().getUnit())));
        TableColumn<FeedIssueRecord, String> issuedByCol = new TableColumn<>("Recorded By");
        issuedByCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRecordedBy()));
        feedTable.getColumns().addAll(issueDateCol, zoneCol, itemCol, quantityCol, issuedByCol);

        HBox heading = new HBox(12, new VBox(4, title, subtitle), new Region(), addBtn);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading.getChildren().get(1), Priority.ALWAYS);
        VBox card = new VBox(12, summary, new Label("PRODUCTION RECORDS"), table, feedTitle, feedTable);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);
        getChildren().addAll(heading, card);
    }

    private void openProductionForm() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Record Farm Production");
        ButtonType saveType = new ButtonType("Save Record", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        DatePicker datePicker = new DatePicker(LocalDate.now());
        ComboBox<ProductionType> typeBox = new ComboBox<>(FXCollections.observableArrayList(ProductionType.values()));
        typeBox.setValue(ProductionType.MILK);
        ComboBox<UnitType> unitBox = new ComboBox<>(FXCollections.observableArrayList(UnitType.values()));
        unitBox.setValue(UnitType.L);
        unitBox.setDisable(true);
        typeBox.valueProperty().addListener((obs, oldType, newType) -> {
            if (newType == ProductionType.MILK) {
                unitBox.setValue(UnitType.L);
                unitBox.setDisable(true);
            } else if (newType == ProductionType.EGGS) {
                unitBox.setValue(UnitType.PCS);
                unitBox.setDisable(true);
            } else {
                unitBox.setDisable(false);
            }
        });
        TextField quantityField = new TextField();
        quantityField.setPromptText("Quantity");
        TextField notesField = new TextField();
        notesField.setPromptText("Optional notes");
        VBox form = new VBox(10,
                field("Date", datePicker),
                field("Output type", typeBox),
                field("Unit", unitBox),
                field("Quantity", quantityField),
                field("Notes", notesField));
        form.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> button);
        while (true) {
            var result = dialog.showAndWait();
            if (result.isEmpty() || result.get() != saveType) return;
            try {
                if (datePicker.getValue() == null) {
                    throw new IllegalArgumentException("Date is required.");
                }
                ProductionRecord record = new ProductionRecord(
                        datePicker.getValue(), typeBox.getValue(),
                        InputValidation.parsePositiveDouble(quantityField.getText(), "Quantity"),
                        unitBox.getValue(), notesField.getText(),
                        ctx.getCurrentUser().getFullName());
                ctx.getFarmData().addProductionRecord(record);
                ctx.recordAudit("Recorded", "Production", record.getType().toString(),
                        record.getQuantity() + " " + record.getUnit().getSymbol());
                if (ctx.save()) {
                    records.setAll(ctx.getFarmData().getProductionRecords());
                    refreshSummary();
                    return;
                }
                return;
            } catch (IllegalArgumentException ex) {
                InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
            }
        }
    }

    private void refreshSummary() {
        LocalDate cutoff = LocalDate.now().minusDays(30);
        List<ProductionRecord> recent = ctx.getFarmData().getProductionRecords().stream()
                .filter(record -> !record.getDate().isBefore(cutoff) && !record.getDate().isAfter(LocalDate.now()))
                .toList();
        double milkLiters = recent.stream().filter(r -> r.getType() == ProductionType.MILK && r.getUnit() == UnitType.L)
                .mapToDouble(ProductionRecord::getQuantity).sum();
        double eggs = recent.stream().filter(r -> r.getType() == ProductionType.EGGS && r.getUnit() == UnitType.PCS)
                .mapToDouble(ProductionRecord::getQuantity).sum();
        summary.setText(String.format(Locale.ROOT,
                "Last 30 days: %,.2f L milk | %,.0f eggs | %d production records",
                milkLiters, eggs, recent.size()));
    }

    private VBox field(String label, Control control) {
        Label title = new Label(label);
        title.getStyleClass().add("field-label");
        return new VBox(4, title, control);
    }
}
