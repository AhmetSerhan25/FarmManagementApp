package com.farm.ui;

import com.farm.model.*;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class AssignDutiesModal extends Stage {
    private final AppContext ctx;

    public AssignDutiesModal(AppContext ctx) {
        this.ctx = ctx;
        initModality(Modality.APPLICATION_MODAL);
        setTitle("Assign Duties");
        buildUI();
    }

    private void buildUI() {
        VBox root = new VBox(18);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ASSIGN DUTIES");
        title.getStyleClass().add("page-title");

        HBox columns = new HBox(28);

        VBox leftCol = new VBox(14);
        leftCol.setPrefWidth(290);

        Label empHeader = new Label("EMPLOYEE & ROLE");
        empHeader.getStyleClass().add("section-title");

        ComboBox<User> empBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getUsers()));
        empBox.setMaxWidth(Double.MAX_VALUE);

        Label roleBadge = new Label("-");
        roleBadge.getStyleClass().addAll("badge", "badge-blue");

        HBox roleRow = new HBox(8, new Label("Current Role:"), roleBadge);
        roleRow.setAlignment(Pos.CENTER_LEFT);

        empBox.valueProperty().addListener((obs, oldU, newU) -> {
            if (newU != null) {
                roleBadge.setText(newU.getRole().getDisplayName());
            }
        });
        if (!ctx.getFarmData().getUsers().isEmpty()) {
            empBox.setValue(ctx.getFarmData().getUsers().get(0));
        }

        Label dutyHeader = new Label("DUTY TYPE");
        dutyHeader.getStyleClass().add("section-title");
        ComboBox<DutyType> dutyTypeBox = new ComboBox<>(FXCollections.observableArrayList(DutyType.values()));
        dutyTypeBox.setValue(DutyType.ROUTINE_SUPERVISION);
        dutyTypeBox.setMaxWidth(Double.MAX_VALUE);

        Label freqHeader = new Label("DUTY FREQUENCY");
        freqHeader.getStyleClass().add("section-title");
        Spinner<Integer> intervalSpinner = new Spinner<>(1, 168, 12);
        intervalSpinner.setEditable(true);
        intervalSpinner.setPrefWidth(90);
        HBox freqRow = new HBox(8, new Label("Repeat interval: Every"), intervalSpinner, new Label("Hour(s)"));
        freqRow.setAlignment(Pos.CENTER_LEFT);

        leftCol.getChildren().addAll(empHeader, empBox, roleRow, dutyHeader, dutyTypeBox, freqHeader, freqRow);

        VBox rightCol = new VBox(10);
        rightCol.setPrefWidth(290);

        Label areasHeader = new Label("RESPONSIBLE AREAS (Paddocks & Coop)");
        areasHeader.getStyleClass().add("section-title");

        VBox paddockBox = new VBox(6);
        VBox coopBox = new VBox(6);
        VBox specialBox = new VBox(6);
        Map<Zone, CheckBox> zoneCheckBoxes = new LinkedHashMap<>();

        for (Zone z : ctx.getFarmData().getZones()) {
            CheckBox cb = new CheckBox(z.getName());
            zoneCheckBoxes.put(z, cb);
            if (z.isQuarantine()) {
                specialBox.getChildren().add(cb);
            } else if (z.getKind() == ZoneKind.COOP) {
                coopBox.getChildren().add(cb);
            } else {
                paddockBox.getChildren().add(cb);
            }
        }

        rightCol.getChildren().add(areasHeader);
        if (!paddockBox.getChildren().isEmpty()) {
            rightCol.getChildren().addAll(subHeader("PADDOCKS & BARNS:"), paddockBox);
        }
        if (!coopBox.getChildren().isEmpty()) {
            rightCol.getChildren().addAll(subHeader("COOPS (Poultry):"), coopBox);
        }
        if (!specialBox.getChildren().isEmpty()) {
            rightCol.getChildren().addAll(subHeader("SPECIAL AREAS:"), specialBox);
        }

        columns.getChildren().addAll(leftCol, rightCol);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button("Save Assignment");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            User selectedUser = empBox.getValue();
            if (selectedUser == null) return;

            Duty duty = new Duty(selectedUser, dutyTypeBox.getValue(), intervalSpinner.getValue(), LocalDateTime.now());
            zoneCheckBoxes.forEach((zone, cb) -> {
                if (cb.isSelected()) {
                    duty.assignArea(zone);
                }
            });
            ctx.getFarmData().getDuties().add(duty);
            ctx.getFarmData().getEngine().generateDutyTasks(LocalDateTime.now());
            ctx.recordAudit("Assigned", "Duty", duty.getDutyType().toString(),
                    selectedUser.getUsername() + ", every " + duty.getRepeatIntervalHours() + " hours");
            ctx.save();
            close();
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, columns, footer);

        Scene scene = new Scene(root, 660, 440);
        URL css = getClass().getResource("/com/farm/ui/application.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        setScene(scene);
    }

    private Label subHeader(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        l.setPadding(new Insets(6, 0, 0, 0));
        return l;
    }
}
