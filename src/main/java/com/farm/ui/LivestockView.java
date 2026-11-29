package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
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

public class LivestockView extends VBox {
    private final AppContext ctx;
    private final ObservableList<Animal> masterList = FXCollections.observableArrayList();
    private Label totalLabel;
    private ComboBox<String> zoneFilter;
    private ComboBox<String> speciesFilter;
    private TextField searchField;

    public LivestockView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        buildUI();
        refreshData();
    }

    private void buildUI() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("LIVESTOCK MANAGEMENT");
        title.getStyleClass().add("page-title");
        totalLabel = new Label("Total Animals: 0 heads");
        totalLabel.getStyleClass().add("page-subtitle");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("+ Add Animal");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openAddAnimalModal());

        header.getChildren().addAll(new VBox(4, title, totalLabel), spacer, addBtn);

        HBox filters = new HBox(12);
        filters.setAlignment(Pos.CENTER_LEFT);

        searchField = new TextField();
        searchField.setPromptText("Search by Ear Tag ID...");
        searchField.setPrefWidth(260);

        zoneFilter = new ComboBox<>();
        zoneFilter.setPrefWidth(170);

        speciesFilter = new ComboBox<>();
        speciesFilter.setPrefWidth(180);

        filters.getChildren().addAll(searchField, new Label("Zone:"), zoneFilter, new Label("Species:"), speciesFilter);

        TableView<Animal> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Animal, String> tagCol = new TableColumn<>("Tag ID");
        tagCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTagId()));

        TableColumn<Animal, String> breedCol = new TableColumn<>("Species / Breed");
        breedCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSpeciesAndBreed()));

        TableColumn<Animal, String> sexCol = new TableColumn<>("Sex");
        sexCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSex().toString()));

        TableColumn<Animal, String> zoneCol = new TableColumn<>("Current Zone");
        zoneCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCurrentZoneName() != null ? d.getValue().getCurrentZoneName() : "-"));

        TableColumn<Animal, String> weightCol = new TableColumn<>("Weight / Target");
        weightCol.setCellValueFactory(d -> {
            Animal a = d.getValue();
            String txt = String.format("%.0f kg", a.getWeightKg());
            if (a.getTargetWeightKg() > 0) txt += String.format(" / %.0f kg", a.getTargetWeightKg());
            return new SimpleStringProperty(txt);
        });

        TableColumn<Animal, String> purposeCol = new TableColumn<>("Purpose");
        purposeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurpose().toString()));

        TableColumn<Animal, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().toString()));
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
                switch (status) {
                    case "Market Ready" -> badge.getStyleClass().add("badge-green");
                    case "Lactating" -> badge.getStyleClass().add("badge-blue");
                    default -> badge.getStyleClass().add("badge-gray");
                }
                setGraphic(badge);
            }
        });

        TableColumn<Animal, String> actionCol = new TableColumn<>("Weigh");
        actionCol.setMaxWidth(95);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button weighBtn = new Button("Weigh");
            {
                weighBtn.getStyleClass().add("btn-secondary");
                weighBtn.setOnAction(e -> openWeighDialog(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : weighBtn);
            }
        });

        table.getColumns().addAll(tagCol, breedCol, sexCol, zoneCol, weightCol, purposeCol, statusCol, actionCol);

        FilteredList<Animal> filtered = new FilteredList<>(masterList, p -> true);
        Runnable applyFilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
            String zSel = zoneFilter.getValue();
            String sSel = speciesFilter.getValue();

            filtered.setPredicate(a -> {
                boolean matchTag = q.isEmpty() || a.getTagId().toLowerCase().contains(q)
                        || a.getBreed().toLowerCase().contains(q);
                boolean matchZone = zSel == null || zSel.equals("All")
                        || (a.getCurrentZoneName() != null && a.getCurrentZoneName().equals(zSel));
                boolean matchSpec = sSel == null || sSel.equals("All")
                        || a.getSpecies().toString().equals(sSel);
                return matchTag && matchZone && matchSpec;
            });
            totalLabel.setText("Total Animals: " + filtered.size() + " heads");
        };

        searchField.textProperty().addListener((o, ov, nv) -> applyFilter.run());
        zoneFilter.valueProperty().addListener((o, ov, nv) -> applyFilter.run());
        speciesFilter.valueProperty().addListener((o, ov, nv) -> applyFilter.run());

        table.setItems(filtered);
        getChildren().addAll(header, filters, table);
    }

    private void refreshData() {
        masterList.setAll(ctx.getFarmData().getAnimals());

        ObservableList<String> zOpts = FXCollections.observableArrayList("All");
        ctx.getFarmData().getZones().forEach(z -> zOpts.add(z.getName()));
        zoneFilter.setItems(zOpts);
        zoneFilter.setValue("All");

        ObservableList<String> sOpts = FXCollections.observableArrayList("All");
        for (Species s : Species.values()) sOpts.add(s.toString());
        speciesFilter.setItems(sOpts);
        speciesFilter.setValue("All");

        totalLabel.setText("Total Animals: " + masterList.size() + " heads");
    }

    private void openWeighDialog(Animal animal) {
        TextInputDialog dialog = new TextInputDialog(String.valueOf(animal.getWeightKg()));
        dialog.setTitle("Log Weight Measurement");
        dialog.setHeaderText("Update weight for Ear Tag: " + animal.getTagId());
        dialog.setContentText("New weight (kg):");
        dialog.showAndWait().ifPresent(val -> {
            try {
                double newWeight = InputValidation.parsePositiveDouble(val, "Weight");
                animal.updateWeight(newWeight);
                ctx.recordAudit("Weight updated", "Animal", animal.getTagId(), "New weight: " + newWeight + " kg");
                ctx.save();
                masterList.setAll(ctx.getFarmData().getAnimals());
            } catch (IllegalArgumentException ex) {
                InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
            }
        });
    }

    private void openAddAnimalModal() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Add New Animal");

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ADD NEW ANIMAL");
        title.getStyleClass().add("page-title");

        HBox cols = new HBox(24);

        VBox left = new VBox(10);
        left.setPrefWidth(280);
        TextField tagField = new TextField();
        tagField.setPromptText("e.g., TR 16 0043 2215");

        ComboBox<Species> speciesBox = new ComboBox<>(FXCollections.observableArrayList(Species.values()));
        speciesBox.setValue(Species.CATTLE);
        speciesBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Sex> sexBox = new ComboBox<>(FXCollections.observableArrayList(Sex.values()));
        sexBox.setValue(Sex.MALE);
        sexBox.setMaxWidth(Double.MAX_VALUE);

        TextField breedField = new TextField("Simmental");
        DatePicker dobPicker = new DatePicker(LocalDate.now().minusMonths(12));
        dobPicker.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Purpose> purposeBox = new ComboBox<>(FXCollections.observableArrayList(Purpose.values()));
        purposeBox.setValue(Purpose.MEAT);
        purposeBox.setMaxWidth(Double.MAX_VALUE);

        TextField weightField = new TextField("220");

        left.getChildren().addAll(
                section("IDENTITY & CLASSIFICATION"),
                field("Ear Tag ID", tagField),
                field("Animal Type", speciesBox),
                field("Gender", sexBox),
                field("Breed", breedField),
                field("Date of Birth", dobPicker),
                field("Purpose", purposeBox),
                field("Initial Weight (kg)", weightField)
        );

        VBox right = new VBox(10);
        right.setPrefWidth(280);
        ObservableList<Zone> compatibleZones = FXCollections.observableArrayList();
        ComboBox<Zone> zoneBox = new ComboBox<>(compatibleZones);
        Runnable refreshCompatibleZones = () -> {
            Species selectedSpecies = speciesBox.getValue();
            Zone previous = zoneBox.getValue();
            compatibleZones.setAll(ctx.getFarmData().getZones().stream()
                    .filter(z -> z.getAnimalType() == selectedSpecies && z.getHeadcount() < z.getCapacity())
                    .toList());
            if (previous != null && compatibleZones.contains(previous)) {
                zoneBox.setValue(previous);
            } else if (!compatibleZones.isEmpty()) {
                zoneBox.setValue(compatibleZones.get(0));
            } else {
                zoneBox.setValue(null);
            }
        };
        speciesBox.valueProperty().addListener((obs, oldSpecies, newSpecies) -> refreshCompatibleZones.run());
        refreshCompatibleZones.run();
        zoneBox.setMaxWidth(Double.MAX_VALUE);

        TextField targetWeightField = new TextField("600");
        CheckBox newlyArrivedCb = new CheckBox("Newly arrived on farm (Enables check-in protocol)");
        newlyArrivedCb.setWrapText(true);

        Label errLabel = new Label();
        errLabel.setStyle("-fx-text-fill: #ef4444;");

        right.getChildren().addAll(
                section("LOCATION & TARGETS"),
                field("Zone / Paddock", zoneBox),
                field("Target Slaughter Weight (kg)", targetWeightField),
                newlyArrivedCb,
                errLabel
        );

        cols.getChildren().addAll(left, right);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                String tag = tagField.getText().trim();
                if (tag.isEmpty()) {
                    errLabel.setText("Tag ID is required.");
                    return;
                }
                if (breedField.getText().trim().isEmpty()) {
                    errLabel.setText("Breed is required.");
                    return;
                }
                if (ctx.getFarmData().findAnimalByTag(tag) != null) {
                    errLabel.setText("Tag ID already exists.");
                    return;
                }
                if (zoneBox.getValue() == null) {
                    errLabel.setText("No compatible zone has available capacity.");
                    return;
                }
                double w = InputValidation.parsePositiveDouble(weightField.getText(), "Weight");
                double tw = targetWeightField.getText().trim().isEmpty()
                        ? 0 : InputValidation.parseNonNegativeDouble(targetWeightField.getText(), "Target weight");

                Animal animal = new Animal(tag, speciesBox.getValue(), breedField.getText().trim(),
                        sexBox.getValue(), dobPicker.getValue(), w, tw, purposeBox.getValue(), zoneBox.getValue());
                ctx.getFarmData().getAnimals().add(animal);

                if (newlyArrivedCb.isSelected()) {
                    User vet = ctx.getFarmData().getUsers().stream()
                            .filter(u -> u.getRole() == Role.VETERINARIAN)
                            .findFirst()
                            .orElse(ctx.getFarmData().getFirstAdmin());
                    ctx.getFarmData().getTasks().add(new Task(
                            ctx.getFarmData().nextTaskId(),
                            tag + " Entry Vaccination & Check-in",
                            TaskType.BIOSECURITY,
                            vet,
                            LocalDateTime.now().plusHours(24),
                            TaskStatus.SCHEDULED,
                            null
                    ));
                }

                ctx.recordAudit("Created", "Animal", tag, speciesBox.getValue() + " / " + breedField.getText().trim());
                if (!ctx.save()) return;
                refreshData();
                modal.close();
            } catch (IllegalArgumentException ex) {
                errLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, cols, footer);

        Scene scene = new Scene(root, 640, 560);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private Label section(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("section-title");
        return l;
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
