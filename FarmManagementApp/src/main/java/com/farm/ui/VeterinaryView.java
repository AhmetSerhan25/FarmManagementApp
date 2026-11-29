package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class VeterinaryView extends VBox {
    private final AppContext ctx;
    private final ObservableList<Treatment> visibleTreatments = FXCollections.observableArrayList();
    private final ObservableList<TreatmentPlan> visiblePlans = FXCollections.observableArrayList();
    private final Map<DiagnosisType, CheckBox> conditionFilters = new LinkedHashMap<>();
    private int selectedDays = 30;

    public VeterinaryView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        buildUI();
        refreshTable();
    }

    private void buildUI() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("VETERINARY & HEALTH MANAGEMENT");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Active Cases, Quarantine & Protocols");
        sub.getStyleClass().add("page-subtitle");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button logBtn = new Button("+ Log Treatment");
        logBtn.getStyleClass().add("btn-secondary");
        logBtn.setOnAction(e -> openLogTreatmentModal());

        Button protoBtn = new Button("+ Add Protocol");
        protoBtn.getStyleClass().add("btn-primary");
        protoBtn.setOnAction(e -> openAddProtocolModal());

        Button startPlanBtn = new Button("+ Start Protocol");
        startPlanBtn.getStyleClass().add("btn-primary");
        startPlanBtn.setOnAction(e -> openStartProtocolModal());

        header.getChildren().addAll(new VBox(4, title, sub), sp, logBtn, protoBtn, startPlanBtn);

        HBox periodRow = new HBox(10);
        int[] periods = {30, 90, 180, 365};
        String[] labels = {"30 Days", "90 Days", "6 Months", "1 Year"};
        List<Button> pButtons = new ArrayList<>();

        for (int i = 0; i < periods.length; i++) {
            int days = periods[i];
            Button b = new Button(labels[i]);
            b.getStyleClass().add(days == selectedDays ? "btn-primary" : "btn-secondary");
            b.setOnAction(e -> {
                selectedDays = days;
                for (Button other : pButtons) {
                    other.getStyleClass().removeAll("btn-primary", "btn-secondary");
                    other.getStyleClass().add(other == b ? "btn-primary" : "btn-secondary");
                }
                refreshTable();
            });
            pButtons.add(b);
            periodRow.getChildren().add(b);
        }

        HBox body = new HBox(18);
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox leftPanel = new VBox(12);
        leftPanel.getStyleClass().add("card");
        HBox.setHgrow(leftPanel, Priority.ALWAYS);

        Label tableTitle = new Label("HEALTH CASES & ACTIVE QUARANTINE");
        tableTitle.getStyleClass().add("section-title");

        TableView<Treatment> table = new TableView<>(visibleTreatments);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Treatment, String> tagCol = new TableColumn<>("Tag ID");
        tagCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAnimal() != null ? d.getValue().getAnimal().getTagId() : "-"));

        TableColumn<Treatment, String> statusCol = new TableColumn<>("Animal Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getHealthStatus().toString()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                badge.getStyleClass().add("badge");
                if ("Critical".equals(status)) badge.getStyleClass().add("badge-red");
                else if ("Healthy".equals(status)) badge.getStyleClass().add("badge-green");
                else badge.getStyleClass().add("badge-orange");
                setGraphic(badge);
            }
        });

        TableColumn<Treatment, String> diagCol = new TableColumn<>("Diagnosis");
        diagCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDiagnosis().toString()));

        TableColumn<Treatment, String> quarCol = new TableColumn<>("Quarantine");
        quarCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().isQuarantined() ? "Quarantined" : "Normal Space"));
        quarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String q, boolean empty) {
                super.updateItem(q, empty);
                if (empty || q == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(q);
                badge.getStyleClass().addAll("badge", "Quarantined".equals(q) ? "badge-green" : "badge-gray");
                setGraphic(badge);
            }
        });

        TableColumn<Treatment, String> medCol = new TableColumn<>("Assigned Meds");
        medCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAssignedMed() != null
                        ? d.getValue().getAssignedMed().getItemName() + String.format(" (%.0f ml)", d.getValue().getDosageMl())
                        : "-"));

        table.getColumns().addAll(tagCol, statusCol, diagCol, quarCol, medCol);

        Label planTitle = new Label("ACTIVE TREATMENT PLANS");
        planTitle.getStyleClass().add("section-title");
        TableView<TreatmentPlan> planTable = new TableView<>(visiblePlans);
        planTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        planTable.setPrefHeight(170);

        TableColumn<TreatmentPlan, String> planAnimalCol = new TableColumn<>("Animal");
        planAnimalCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAnimal().getTagId()));
        TableColumn<TreatmentPlan, String> planNameCol = new TableColumn<>("Protocol");
        planNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProtocol().getProtocolName()));
        TableColumn<TreatmentPlan, String> planProgressCol = new TableColumn<>("Progress");
        planProgressCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCompletedDoses() + " / " + d.getValue().getTotalDoses() + " doses"));
        TableColumn<TreatmentPlan, String> planDueCol = new TableColumn<>("Next Dose");
        planDueCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getNextDueAt().format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))));
        planTable.getColumns().addAll(planAnimalCol, planNameCol, planProgressCol, planDueCol);
        leftPanel.getChildren().addAll(tableTitle, table, planTitle, planTable);

        VBox rightPanel = new VBox(10);
        rightPanel.getStyleClass().add("card");
        rightPanel.setPrefWidth(240);

        Label condTitle = new Label("HEALTH CONDITIONS");
        condTitle.getStyleClass().add("section-title");
        Label condSub = new Label("ACTIVE CONDITIONS");
        condSub.getStyleClass().add("field-label");
        rightPanel.getChildren().addAll(condTitle, condSub);

        for (DiagnosisType dt : DiagnosisType.values()) {
            if (dt == DiagnosisType.NO_ISSUE) continue;
            CheckBox cb = new CheckBox(dt.toString());
            cb.setSelected(true);
            cb.setOnAction(e -> refreshTable());
            conditionFilters.put(dt, cb);
            rightPanel.getChildren().add(cb);
        }

        body.getChildren().addAll(leftPanel, rightPanel);
        getChildren().addAll(header, periodRow, body);
    }

    private void refreshTable() {
        LocalDate cutoff = LocalDate.now().minusDays(selectedDays);
        List<Treatment> filtered = ctx.getFarmData().getTreatments().stream()
                .filter(t -> !t.getDate().isBefore(cutoff))
                .filter(t -> {
                    CheckBox cb = conditionFilters.get(t.getDiagnosis());
                    return cb == null || cb.isSelected();
                })
                .collect(Collectors.toList());
        visibleTreatments.setAll(filtered);
        visiblePlans.setAll(ctx.getFarmData().getTreatmentPlans().stream()
                .filter(TreatmentPlan::isActive)
                .toList());
    }

    private void openStartProtocolModal() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Start Treatment Protocol");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        ComboBox<Animal> animalBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getAnimals()));
        if (!ctx.getFarmData().getAnimals().isEmpty()) animalBox.setValue(ctx.getFarmData().getAnimals().get(0));
        animalBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Protocol> protocolBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getProtocols()));
        if (!ctx.getFarmData().getProtocols().isEmpty()) protocolBox.setValue(ctx.getFarmData().getProtocols().get(0));
        protocolBox.setMaxWidth(Double.MAX_VALUE);

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setStyle("-fx-text-fill: #ef4444;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());
        Button startBtn = new Button("Start Course");
        startBtn.getStyleClass().add("btn-primary");
        startBtn.setOnAction(e -> {
            User assignee = ctx.getCurrentUser().getRole() == Role.VETERINARIAN
                    ? ctx.getCurrentUser()
                    : ctx.getFarmData().getUsers().stream()
                            .filter(user -> user.getRole() == Role.VETERINARIAN)
                            .findFirst()
                            .orElse(ctx.getFarmData().getFirstAdmin());
            try {
                if (animalBox.getValue() == null || protocolBox.getValue() == null || assignee == null) {
                    throw new IllegalArgumentException("Select an animal and protocol, and ensure an assignee exists.");
                }
                ctx.getFarmData().startTreatmentPlan(
                        animalBox.getValue(), protocolBox.getValue(), assignee, LocalDateTime.now());
                ctx.recordAudit("Started", "Treatment plan", animalBox.getValue().getTagId(),
                        protocolBox.getValue().getProtocolName());
                if (!ctx.save()) return;
                refreshTable();
                modal.close();
            } catch (IllegalArgumentException ex) {
                feedback.setText(ex.getMessage());
            }
        });

        HBox buttons = new HBox(10, cancelBtn, startBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        root.getChildren().addAll(
                new Label("A dose task will be created immediately; later doses follow the saved frequency."),
                field("Animal", animalBox),
                field("Protocol", protocolBox),
                feedback,
                buttons
        );
        Scene scene = new Scene(root, 450, 320);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private void openAddProtocolModal() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Add Treatment Protocol");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ADD TREATMENT PROTOCOL");
        title.getStyleClass().add("page-title");

        TextField nameField = new TextField();
        nameField.setPromptText("e.g., Standard Respiratory Care");

        ComboBox<DiagnosisType> diagBox = new ComboBox<>(FXCollections.observableArrayList(
                Arrays.stream(DiagnosisType.values()).filter(d -> d != DiagnosisType.NO_ISSUE).toList()));
        diagBox.setValue(DiagnosisType.RESPIRATORY);
        diagBox.setMaxWidth(Double.MAX_VALUE);

        List<InventoryItem> meds = ctx.getFarmData().getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.MEDICATION).toList();
        ComboBox<InventoryItem> medBox = new ComboBox<>(FXCollections.observableArrayList(meds));
        if (!meds.isEmpty()) medBox.setValue(meds.get(0));
        medBox.setMaxWidth(Double.MAX_VALUE);

        TextField dosageField = new TextField("25");
        TextField freqField = new TextField("12");
        TextField durField = new TextField("5");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");
        CheckBox autoQuarCb = new CheckBox("Automatically mark animal as \"Quarantined\"");
        autoQuarCb.setSelected(true);

        HBox schedRow = new HBox(12, field("Repeat every (Hours)", freqField), field("Duration (Days)", durField));

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Protocol");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                if (nameField.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Protocol name is required.");
                }
                boolean duplicateName = ctx.getFarmData().getProtocols().stream()
                        .anyMatch(existing -> existing.getProtocolName().equalsIgnoreCase(nameField.getText().trim()));
                if (duplicateName) {
                    throw new IllegalArgumentException("A treatment protocol with this name already exists.");
                }
                Protocol p = new Protocol(
                        nameField.getText().trim(),
                        diagBox.getValue(),
                        medBox.getValue(),
                        InputValidation.parsePositiveDouble(dosageField.getText(), "Dosage"),
                        InputValidation.parsePositiveInteger(freqField.getText(), "Frequency"),
                        InputValidation.parsePositiveInteger(durField.getText(), "Duration"),
                        autoQuarCb.isSelected()
                );
                ctx.getFarmData().getProtocols().add(p);
                ctx.recordAudit("Created", "Treatment protocol", p.getProtocolName(),
                        "Diagnosis: " + p.getTargetDiagnosis());
                if (!ctx.save()) return;
                modal.close();
            } catch (IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Protocol Name", nameField),
                field("Target Diagnosis", diagBox),
                field("Default Medication", medBox),
                field("Dosage per Application (ml)", dosageField),
                schedRow,
                autoQuarCb,
                errorLabel,
                footer);

        Scene scene = new Scene(root, 460, 480);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private void openLogTreatmentModal() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Log Treatment");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("LOG TREATMENT");
        title.getStyleClass().add("page-title");

        ComboBox<Animal> animalBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getAnimals()));
        if (!ctx.getFarmData().getAnimals().isEmpty()) animalBox.setValue(ctx.getFarmData().getAnimals().get(0));
        animalBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<HealthStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(HealthStatus.values()));
        statusBox.setValue(HealthStatus.ILLNESS);
        statusBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<DiagnosisType> diagBox = new ComboBox<>(FXCollections.observableArrayList(
                Arrays.stream(DiagnosisType.values()).filter(d -> d != DiagnosisType.NO_ISSUE).toList()));
        diagBox.setValue(DiagnosisType.RESPIRATORY);
        diagBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Protocol> protoBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getProtocols()));
        protoBox.setPromptText("Optional: Apply Saved Protocol");
        protoBox.setMaxWidth(Double.MAX_VALUE);

        List<InventoryItem> meds = ctx.getFarmData().getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.MEDICATION).toList();
        ComboBox<InventoryItem> medBox = new ComboBox<>(FXCollections.observableArrayList(meds));
        if (!meds.isEmpty()) medBox.setValue(meds.get(0));
        medBox.setMaxWidth(Double.MAX_VALUE);

        TextField dosageField = new TextField("25");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");

        ToggleGroup quarGroup = new ToggleGroup();
        RadioButton quarRb = new RadioButton("Quarantined");
        quarRb.setToggleGroup(quarGroup);
        RadioButton normRb = new RadioButton("Normal Space");
        normRb.setToggleGroup(quarGroup);
        normRb.setSelected(true);
        HBox quarRow = new HBox(16, quarRb, normRb);

        protoBox.valueProperty().addListener((o, ov, p) -> {
            if (p != null) {
                if (p.getDefaultMed() != null) medBox.setValue(p.getDefaultMed());
                dosageField.setText(String.valueOf(p.getDosageMl()));
                diagBox.setValue(p.getTargetDiagnosis());
                if (p.isAutoQuarantine()) quarRb.setSelected(true);
            }
        });

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Treatment");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            Animal animal = animalBox.getValue();
            if (animal == null) {
                errorLabel.setText("Select an animal.");
                return;
            }
            try {
                InventoryItem selectedMedication = medBox.getValue();
                double dosage = selectedMedication == null
                        ? InputValidation.parseNonNegativeDouble(dosageField.getText(), "Dosage")
                        : InputValidation.parsePositiveDouble(dosageField.getText(), "Dosage");
                Treatment t = new Treatment(
                        animal,
                        diagBox.getValue(),
                        statusBox.getValue(),
                        selectedMedication,
                        dosage,
                        quarRb.isSelected(),
                        LocalDate.now()
                );
                if (protoBox.getValue() != null) {
                    t.applyProtocol(protoBox.getValue());
                }
                ctx.getFarmData().logTreatment(t);
                ctx.recordAudit("Treatment logged", "Animal", animal.getTagId(),
                        "Diagnosis: " + t.getDiagnosis() + ", dosage: " + t.getDosageMl() + " ml");
                if (!ctx.save()) return;
                refreshTable();
                modal.close();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Animal", animalBox),
                field("Animal Status", statusBox),
                field("Diagnosis (Health Condition)", diagBox),
                field("Apply Saved Protocol (Optional)", protoBox),
                field("Assigned Medication", medBox),
                field("Dosage Amount (ml)", dosageField),
                errorLabel,
                quarRow,
                footer);

        Scene scene = new Scene(root, 460, 560);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
