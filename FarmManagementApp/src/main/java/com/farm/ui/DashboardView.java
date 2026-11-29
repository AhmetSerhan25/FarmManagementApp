package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class DashboardView extends VBox {
    private final AppContext ctx;

    public DashboardView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(18);
        buildUI();
    }

    private void buildUI() {
        getChildren().clear();
        FarmData data = ctx.getFarmData();
        User user = ctx.getCurrentUser();

        Label welcome = new Label("WELCOME BACK, " + user.getFullName().toUpperCase());
        welcome.getStyleClass().add("page-title");

        String todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));
        Label dateLabel = new Label("Today is " + todayStr);
        dateLabel.getStyleClass().add("page-subtitle");

        List<Task> myTasks = data.getTasksFor(user);
        long pendingCount = myTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getStatus() != TaskStatus.REJECTED)
                .count();
        long completedCount = myTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED
                        && t.getCompletedAt() != null
                        && t.getCompletedAt().toLocalDate().equals(LocalDate.now()))
                .count();
        long activeAlerts = data.getAlerts().stream().filter(a -> !a.isAcknowledged()).count();

        InventoryItem lowestFeed = data.getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.FEED)
                .min(Comparator.comparingDouble(InventoryItem::getInStock))
                .orElse(null);

        HBox cards = new HBox(12,
                metricCard("Total Livestock", data.getAnimals().size() + " heads", "Active herd", "card-green"),
                metricCard("Lowest Feed Stock",
                        lowestFeed != null ? lowestFeed.getItemName() : "-",
                        lowestFeed != null ? lowestFeed.getFormattedStock() + " remaining" : "No feed items", "card"),
                metricCard("Pending Tasks", pendingCount + " tasks", "Assigned / active", "card"),
                metricCard("Completed Today", completedCount + " tasks", "Finished items", "card"),
                metricCard("Active Alerts", activeAlerts + " Alert(s)", activeAlerts > 0 ? "Needs attention" : "All clear",
                        activeAlerts > 0 ? "card-red" : "card")
        );
        for (var node : cards.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        HBox bottomRow = new HBox(18);
        VBox.setVgrow(bottomRow, Priority.ALWAYS);

        VBox todoPanel = buildTodoPanel(myTasks);
        HBox.setHgrow(todoPanel, Priority.ALWAYS);

        VBox notifPanel = buildNotificationsPanel(data);
        notifPanel.setPrefWidth(320);

        bottomRow.getChildren().addAll(todoPanel, notifPanel);
        getChildren().addAll(new VBox(4, welcome, dateLabel), cards, bottomRow);
    }

    private VBox metricCard(String title, String value, String sub, String styleClass) {
        VBox card = new VBox(6);
        card.getStyleClass().add(styleClass);
        Label t = new Label(title);
        t.getStyleClass().add("field-label");
        Label v = new Label(value);
        v.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");
        Label s = new Label(sub);
        s.getStyleClass().add("page-subtitle");
        card.getChildren().addAll(t, v, s);
        return card;
    }

    private VBox buildTodoPanel(List<Task> tasks) {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        Label title = new Label("TO-DO LIST (TASKS)");
        title.getStyleClass().add("section-title");

        TableView<Task> table = new TableView<>(FXCollections.observableArrayList(tasks));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Task, String> typeCol = new TableColumn<>("TASK TYPE");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getType().toString()));
        typeCol.setMaxWidth(120);

        TableColumn<Task, String> descCol = new TableColumn<>("DESCRIPTION");
        descCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));

        TableColumn<Task, String> assigneeCol = new TableColumn<>("ASSIGNED TO");
        assigneeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAssignedTo() != null ? d.getValue().getAssignedTo().getFullName() : "Unassigned"));
        assigneeCol.setMaxWidth(140);

        TableColumn<Task, String> actionCol = new TableColumn<>("STATUS / ACTION");
        actionCol.setMaxWidth(145);
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                Task task = getTableView().getItems().get(getIndex());
                if (task.getStatus() == TaskStatus.PENDING_APPROVAL && ctx.getCurrentUser().getRole() == Role.ADMIN) {
                    if (task.getType() == TaskType.AUTO_ORDER) {
                        Button approveBtn = new Button("Approve Order");
                        Button rejectBtn = new Button("Reject");
                        approveBtn.getStyleClass().add("btn-primary");
                        rejectBtn.getStyleClass().add("btn-danger");
                        approveBtn.setOnAction(e -> approvePurchaseOrder(task));
                        rejectBtn.setOnAction(e -> {
                            task.reject();
                            ctx.recordAudit("Rejected", "Purchase order", task.getTitle(), "");
                            if (ctx.save()) buildUI();
                        });
                        setGraphic(new HBox(4, approveBtn, rejectBtn));
                    } else {
                        Button approveBtn = new Button("Approve");
                        approveBtn.getStyleClass().add("btn-primary");
                        approveBtn.setOnAction(e -> {
                            task.approve();
                            ctx.recordAudit("Approved", "Task", Integer.toString(task.getTaskId()), task.getTitle());
                            if (ctx.save()) buildUI();
                        });
                        setGraphic(approveBtn);
                    }
                } else if (task.getStatus() == TaskStatus.APPROVED
                        && task.getType() == TaskType.AUTO_ORDER
                        && ctx.getCurrentUser().getRole() == Role.ADMIN) {
                    Button receiveBtn = new Button("Receive");
                    receiveBtn.getStyleClass().add("btn-primary");
                    receiveBtn.setOnAction(e -> {
                        try {
                            ctx.getFarmData().receivePurchaseOrder(
                                    task, ctx.getCurrentUser(), java.time.LocalDateTime.now());
                            ctx.recordAudit("Received", "Purchase order", task.getTitle(),
                                    task.getOrderQuantity() + " " + task.getRelatedItem().getUnit().getSymbol()
                                            + " from " + task.getOrderSupplier());
                            if (ctx.save()) buildUI();
                        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
                            InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
                        }
                    });
                    setGraphic(receiveBtn);
                } else if (task.getStatus() != TaskStatus.COMPLETED) {
                    if (task.getStatus() == TaskStatus.REJECTED) {
                        Label rejected = new Label("Rejected");
                        rejected.getStyleClass().addAll("badge", "badge-red");
                        setGraphic(rejected);
                        return;
                    }
                    Button doneBtn = new Button("Complete");
                    doneBtn.getStyleClass().add("btn-secondary");
                    doneBtn.setOnAction(e -> {
                        try {
                            ctx.getFarmData().completeTask(
                                    task, ctx.getCurrentUser(), java.time.LocalDateTime.now());
                        ctx.recordAudit("Completed", "Task", Integer.toString(task.getTaskId()), task.getTitle());
                            if (ctx.save()) buildUI();
                        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
                            InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
                        }
                    });
                    setGraphic(doneBtn);
                } else {
                    Label doneBadge = new Label("Completed");
                    doneBadge.getStyleClass().addAll("badge", "badge-green");
                    setGraphic(doneBadge);
                }
            }
        });

        table.getColumns().addAll(typeCol, descCol, assigneeCol, actionCol);
        panel.getChildren().addAll(title, table);
        return panel;
    }

    private VBox buildNotificationsPanel(FarmData data) {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        Label title = new Label("NOTIFICATIONS & QUICK ACTIONS");
        title.getStyleClass().add("section-title");

        VBox alertList = new VBox(8);
        for (com.farm.model.Alert alert : data.getAlerts()) {
            if (alert.isAcknowledged()) continue;
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: #23272a; -fx-padding: 10; -fx-background-radius: 6;");

            Label msg = new Label(alert.getMessage());
            msg.setWrapText(true);
            msg.setStyle(alert.getSeverity() == Severity.CRITICAL
                    ? "-fx-text-fill: #f87171; -fx-font-size: 12px;"
                    : "-fx-text-fill: #fbbf24; -fx-font-size: 12px;");
            HBox.setHgrow(msg, Priority.ALWAYS);

            Button dismiss = new Button("✓");
            dismiss.getStyleClass().add("btn-secondary");
            dismiss.setOnAction(e -> {
                alert.acknowledge();
                ctx.recordAudit("Acknowledged", "Alert", Integer.toString(alert.getAlertId()), alert.getMessage());
                ctx.save();
                buildUI();
            });
            row.getChildren().addAll(msg, dismiss);
            alertList.getChildren().add(row);
        }

        if (alertList.getChildren().isEmpty()) {
            Label noAlert = new Label("No active alerts.");
            noAlert.getStyleClass().add("page-subtitle");
            alertList.getChildren().add(noAlert);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox staffBox = new VBox(4);
        staffBox.setStyle("-fx-background-color: #23272a; -fx-padding: 12; -fx-background-radius: 8;");
        Label staffHeader = new Label("STAFF STATUS");
        staffHeader.getStyleClass().add("field-label");
        Label staffCount = new Label(data.getUsers().size() + " Staff Accounts Registered");
        staffCount.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");
        staffBox.getChildren().addAll(staffHeader, staffCount);

        panel.getChildren().addAll(title, alertList, spacer, staffBox);
        return panel;
    }

    private void approvePurchaseOrder(Task task) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Approve Purchase Order");
        dialog.setHeaderText(task.getRelatedItem().getItemName());
        ButtonType approveType = new ButtonType("Approve Order", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(approveType, ButtonType.CANCEL);

        TextField supplierField = new TextField();
        supplierField.setPromptText("Supplier name");
        double suggestedQuantity = Math.max(task.getRelatedItem().getThreshold(),
                task.getRelatedItem().getThreshold() * 2 - task.getRelatedItem().getInStock());
        TextField quantityField = new TextField(String.valueOf(suggestedQuantity));
        VBox fields = new VBox(10,
                new Label("Supplier"), supplierField,
                new Label("Order quantity (" + task.getRelatedItem().getUnit().getSymbol() + ")"), quantityField);
        fields.setPadding(new javafx.geometry.Insets(12));
        dialog.getDialogPane().setContent(fields);

        dialog.showAndWait().filter(approveType::equals).ifPresent(button -> {
            try {
                if (supplierField.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Supplier is required.");
                }
                double quantity = InputValidation.parsePositiveDouble(quantityField.getText(), "Order quantity");
                task.approvePurchaseOrder(supplierField.getText(), quantity);
                ctx.recordAudit("Approved", "Purchase order", task.getTitle(),
                        quantity + " " + task.getRelatedItem().getUnit().getSymbol()
                                + " from " + supplierField.getText().trim());
                if (ctx.save()) buildUI();
            } catch (IllegalArgumentException ex) {
                InputValidation.showError(getScene() == null ? null : getScene().getWindow(), ex.getMessage());
            }
        });
    }
}
