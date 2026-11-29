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
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class RationsView extends VBox {
    private final AppContext ctx;
    private final ObservableList<Zone> zoneList = FXCollections.observableArrayList();
    private final ObservableList<Animal> selectedZoneAnimals = FXCollections.observableArrayList();
    private TableView<Zone> zoneTable;
    private TableView<Animal> animalTable;
    private Label rightPanelTitle;
    private ComboBox<String> speciesFilter;
    private TextField searchTagField;

    public RationsView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        buildUI();
        refreshZones();
    }

    private void buildUI() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("RATIONS & FEEDING MANAGEMENT");
        title.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveBtn = new Button("Save Changes");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            ctx.save();
            zoneTable.refresh();
            animalTable.refresh();
        });
        Button issueFeedBtn = new Button("Log Feed Issue");
        issueFeedBtn.getStyleClass().add("btn-secondary");
        issueFeedBtn.setOnAction(e -> openFeedIssueDialog());

        header.getChildren().addAll(title, spacer, issueFeedBtn, saveBtn);

        HBox filters = new HBox(12);
        filters.setAlignment(Pos.CENTER_LEFT);
        searchTagField = new TextField();
        searchTagField.setPromptText("Search Tag ID...");
        searchTagField.setPrefWidth(220);

        speciesFilter = new ComboBox<>(FXCollections.observableArrayList("All", "Cattle", "Sheep", "Poultry"));
        speciesFilter.setValue("All");
        speciesFilter.valueProperty().addListener((o, ov, nv) -> refreshZones());
        searchTagField.textProperty().addListener((o, ov, nv) -> loadSelectedZoneAnimals());

        filters.getChildren().addAll(searchTagField, new Label("Animal Type:"), speciesFilter);

        HBox split = new HBox(18);
        VBox.setVgrow(split, Priority.ALWAYS);

        VBox leftPanel = buildZonePanel();
        leftPanel.setPrefWidth(440);

        VBox rightPanel = buildAnimalConsumptionPanel();
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        split.getChildren().addAll(leftPanel, rightPanel);
        getChildren().addAll(header, filters, split);
    }

    private VBox buildZonePanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label lTitle = new Label("PADDOCK / ZONE OVERVIEW");
        lTitle.getStyleClass().add("section-title");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button addZoneBtn = new Button("+ Add");
        addZoneBtn.getStyleClass().add("btn-primary");
        addZoneBtn.setOnAction(e -> openAddZoneModal());
        top.getChildren().addAll(lTitle, sp, addZoneBtn);

        zoneTable = new TableView<>(zoneList);
        zoneTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(zoneTable, Priority.ALWAYS);

        TableColumn<Zone, String> nameCol = new TableColumn<>("Zone Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));

        TableColumn<Zone, String> countCol = new TableColumn<>("Headcount");
        countCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getHeadcount() + " heads"));

        TableColumn<Zone, String> feedCol = new TableColumn<>("Avg Feed");
        feedCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.1f kg/head", d.getValue().getAverageDailyFeed())));

        TableColumn<Zone, String> waterCol = new TableColumn<>("Avg Water");
        waterCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.1f L/head", d.getValue().getAverageDailyWater())));

        zoneTable.getColumns().addAll(nameCol, countCol, feedCol, waterCol);
        zoneTable.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> loadSelectedZoneAnimals());

        panel.getChildren().addAll(top, zoneTable);
        return panel;
    }

    private VBox buildAnimalConsumptionPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        rightPanelTitle = new Label("INDIVIDUAL CONSUMPTION & HEALTH");
        rightPanelTitle.getStyleClass().add("section-title");

        animalTable = new TableView<>(selectedZoneAnimals);
        animalTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(animalTable, Priority.ALWAYS);

        TableColumn<Animal, String> tagCol = new TableColumn<>("Tag ID");
        tagCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTagId()));
        tagCol.setMaxWidth(90);

        TableColumn<Animal, String> statusCol = new TableColumn<>("Animal Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().toString()));

        TableColumn<Animal, String> feedCol = new TableColumn<>("Daily Feed (kg)");
        feedCol.setCellFactory(col -> new TableCell<>() {
            private final TextField tf = new TextField();
            {
                tf.setMaxWidth(85);
                tf.focusedProperty().addListener((obs, wasF, isF) -> {
                    if (!isF && getIndex() >= 0 && getIndex() < getTableView().getItems().size()) {
                        try {
                            Animal a = getTableView().getItems().get(getIndex());
                            a.setDailyFeedKg(InputValidation.parseNonNegativeDouble(tf.getText(), "Daily feed"));
                            zoneTable.refresh();
                        } catch (IllegalArgumentException ex) {
                            InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
                        }
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Animal a = getTableView().getItems().get(getIndex());
                    tf.setText(String.format(Locale.ROOT, "%.1f", a.getDailyFeedKg()));
                    setGraphic(tf);
                }
            }
        });

        TableColumn<Animal, String> waterCol = new TableColumn<>("Daily Water (L)");
        waterCol.setCellFactory(col -> new TableCell<>() {
            private final TextField tf = new TextField();
            {
                tf.setMaxWidth(85);
                tf.focusedProperty().addListener((obs, wasF, isF) -> {
                    if (!isF && getIndex() >= 0 && getIndex() < getTableView().getItems().size()) {
                        try {
                            Animal a = getTableView().getItems().get(getIndex());
                            a.setDailyWaterL(InputValidation.parseNonNegativeDouble(tf.getText(), "Daily water"));
                            zoneTable.refresh();
                        } catch (IllegalArgumentException ex) {
                            InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
                        }
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Animal a = getTableView().getItems().get(getIndex());
                    tf.setText(String.format(Locale.ROOT, "%.1f", a.getDailyWaterL()));
                    setGraphic(tf);
                }
            }
        });

        TableColumn<Animal, String> healthCol = new TableColumn<>("Active Health Issue");
        healthCol.setCellFactory(col -> new TableCell<>() {
            private final ComboBox<DiagnosisType> cb = new ComboBox<>(FXCollections.observableArrayList(DiagnosisType.values()));
            {
                cb.setMaxWidth(Double.MAX_VALUE);
                cb.setOnAction(e -> {
                    if (getIndex() >= 0 && getIndex() < getTableView().getItems().size()) {
                        getTableView().getItems().get(getIndex()).setActiveHealthIssue(cb.getValue());
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Animal a = getTableView().getItems().get(getIndex());
                    cb.setValue(a.getActiveHealthIssue() != null ? a.getActiveHealthIssue() : DiagnosisType.NO_ISSUE);
                    setGraphic(cb);
                }
            }
        });

        animalTable.getColumns().addAll(tagCol, statusCol, feedCol, waterCol, healthCol);
        panel.getChildren().addAll(rightPanelTitle, animalTable);
        return panel;
    }

    private void refreshZones() {
        String sFilter = speciesFilter.getValue();
        List<Zone> filtered = ctx.getFarmData().getZones().stream()
                .filter(z -> sFilter == null || sFilter.equals("All") || z.getAnimalType().toString().equals(sFilter))
                .collect(Collectors.toList());
        zoneList.setAll(filtered);
        if (!zoneList.isEmpty()) {
            zoneTable.getSelectionModel().selectFirst();
        }
        loadSelectedZoneAnimals();
    }

    private void loadSelectedZoneAnimals() {
        Zone sel = zoneTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            rightPanelTitle.setText("INDIVIDUAL CONSUMPTION & HEALTH");
            selectedZoneAnimals.clear();
            return;
        }
        rightPanelTitle.setText("INDIVIDUAL CONSUMPTION & HEALTH (" + sel.getName() + ")");
        String q = searchTagField.getText() == null ? "" : searchTagField.getText().toLowerCase().trim();
        List<Animal> list = sel.getAnimals().stream()
                .filter(a -> q.isEmpty() || a.getTagId().toLowerCase().contains(q))
                .collect(Collectors.toList());
        selectedZoneAnimals.setAll(list);
    }

    private void openAddZoneModal() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Add New Zone / Paddock");

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ADD NEW ZONE / PADDOCK");
        title.getStyleClass().add("page-title");

        HBox cols = new HBox(24);
        VBox left = new VBox(10);
        left.setPrefWidth(260);
        TextField nameField = new TextField();
        nameField.setPromptText("e.g., Paddock 14 or Barn B");
        ComboBox<Species> speciesBox = new ComboBox<>(FXCollections.observableArrayList(Species.values()));
        speciesBox.setValue(Species.CATTLE);
        speciesBox.setMaxWidth(Double.MAX_VALUE);
        ComboBox<ZoneKind> kindBox = new ComboBox<>(FXCollections.observableArrayList(ZoneKind.values()));
        kindBox.setValue(ZoneKind.PADDOCK);
        kindBox.setMaxWidth(Double.MAX_VALUE);
        TextField capField = new TextField("50");

        left.getChildren().addAll(
                field("Zone / Paddock Name", nameField),
                field("Associated Animal Type", speciesBox),
                field("Zone Kind", kindBox),
                field("Max Capacity (heads)", capField)
        );

        VBox right = new VBox(10);
        right.setPrefWidth(260);
        List<InventoryItem> feeds = ctx.getFarmData().getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.FEED)
                .collect(Collectors.toList());
        ComboBox<InventoryItem> rationBox = new ComboBox<>(FXCollections.observableArrayList(feeds));
        if (!feeds.isEmpty()) rationBox.setValue(feeds.get(0));
        rationBox.setMaxWidth(Double.MAX_VALUE);

        TextField feedField = new TextField("12.0");
        TextField waterField = new TextField("28.0");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");
        CheckBox quarantineCb = new CheckBox("Is Quarantine Zone? (For sick/isolated animals)");
        quarantineCb.setWrapText(true);

        right.getChildren().addAll(
                field("Initial Ration Assignment", rationBox),
                field("Target Feed per Head (kg)", feedField),
                field("Target Water per Head (L)", waterField),
                quarantineCb,
                errorLabel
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
                if (nameField.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Zone name is required.");
                }
                if (ctx.getFarmData().findZoneByName(nameField.getText().trim()) != null) {
                    throw new IllegalArgumentException("A zone with this name already exists.");
                }
                Zone z = new Zone(
                        nameField.getText().trim(),
                        speciesBox.getValue(),
                        kindBox.getValue(),
                        InputValidation.parsePositiveInteger(capField.getText(), "Capacity"),
                        InputValidation.parseNonNegativeDouble(feedField.getText(), "Feed per head"),
                        InputValidation.parseNonNegativeDouble(waterField.getText(), "Water per head"),
                        rationBox.getValue(),
                        quarantineCb.isSelected()
                );
                ctx.getFarmData().getZones().add(z);
                if (!ctx.save()) return;
                refreshZones();
                modal.close();
            } catch (IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, cols, footer);

        Scene scene = new Scene(root, 600, 400);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private void openFeedIssueDialog() {
        List<InventoryItem> feeds = ctx.getFarmData().getInventory().stream()
                .filter(item -> item.getCategory() == ItemCategory.FEED)
                .toList();
        if (feeds.isEmpty() || ctx.getFarmData().getZones().isEmpty()) {
            InputValidation.showError(getScene() == null ? null : getScene().getWindow(),
                    "Add a zone and a feed inventory item before recording feed consumption.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Log Actual Feed Issue");
        ButtonType saveType = new ButtonType("Issue Feed", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        ComboBox<Zone> zoneBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getZones()));
        zoneBox.setValue(ctx.getFarmData().getZones().get(0));
        ComboBox<InventoryItem> feedBox = new ComboBox<>(FXCollections.observableArrayList(feeds));
        feedBox.setValue(feeds.get(0));
        zoneBox.valueProperty().addListener((obs, oldZone, newZone) -> {
            if (newZone != null && newZone.getFeedItem() != null && feeds.contains(newZone.getFeedItem())) {
                feedBox.setValue(newZone.getFeedItem());
            }
        });
        TextField quantityField = new TextField();
        quantityField.setPromptText("Quantity consumed");
        VBox form = new VBox(10,
                field("Zone", zoneBox), field("Feed item", feedBox), field("Quantity", quantityField));
        form.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(form);

        var result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != saveType) return;
        try {
            double quantity = InputValidation.parsePositiveDouble(quantityField.getText(), "Quantity");
            ctx.getFarmData().logFeedIssue(zoneBox.getValue(), feedBox.getValue(), quantity,
                    java.time.LocalDateTime.now(), ctx.getCurrentUser().getFullName());
            ctx.recordAudit("Feed issued", "Inventory", feedBox.getValue().getItemName(),
                    quantity + " " + feedBox.getValue().getUnit().getSymbol() + " to " + zoneBox.getValue().getName());
            if (ctx.save()) zoneTable.refresh();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
        }
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
