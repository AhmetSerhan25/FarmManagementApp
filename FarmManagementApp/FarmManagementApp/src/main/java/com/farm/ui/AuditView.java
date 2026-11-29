package com.farm.ui;

import com.farm.model.AuditEvent;
import com.farm.model.Role;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

public class AuditView extends VBox {
    public AuditView(AppContext ctx) {
        if (ctx.getCurrentUser() == null || ctx.getCurrentUser().getRole() != Role.ADMIN) {
            throw new SecurityException("Audit history is restricted to administrators.");
        }

        setSpacing(16);
        Label title = new Label("AUDIT LOG");
        title.getStyleClass().add("page-title");

        TableView<AuditEvent> table = new TableView<>(
                FXCollections.observableArrayList(ctx.getFarmData().getAuditEvents()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        TableColumn<AuditEvent, String> dateCol = new TableColumn<>("Time");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getOccurredAt().format(formatter)));
        TableColumn<AuditEvent, String> actorCol = new TableColumn<>("User");
        actorCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getActorName()));
        TableColumn<AuditEvent, String> actionCol = new TableColumn<>("Action");
        actionCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAction()));
        TableColumn<AuditEvent, String> entityCol = new TableColumn<>("Record");
        entityCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEntityType() + " " + d.getValue().getEntityId()));
        TableColumn<AuditEvent, String> detailsCol = new TableColumn<>("Details");
        detailsCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDetails()));
        table.getColumns().addAll(dateCol, actorCol, actionCol, entityCol, detailsCol);
        getChildren().addAll(title, table);
    }
}
