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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FinanceView extends VBox {
    private final AppContext ctx;
    private final ObservableList<Transaction> visibleTx = FXCollections.observableArrayList();
    private int selectedDays = 30;

    private Label netProfitVal;
    private Label yieldRevVal;
    private Label tradeVal;
    private Label stockCostVal;

    public FinanceView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        buildUI();
        refreshData();
    }

    private void buildUI() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("YIELD & FINANCIAL ANALYTICS");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Profitability, Production Yield & Expense Tracking");
        sub.getStyleClass().add("page-subtitle");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button expBtn = new Button("+ Add Expense/Cost");
        expBtn.getStyleClass().add("btn-secondary");
        expBtn.setOnAction(e -> openTransactionModal(TransactionType.EXPENSE));

        Button revBtn = new Button("+ Add Revenue/Income");
        revBtn.getStyleClass().add("btn-primary");
        revBtn.setOnAction(e -> openTransactionModal(TransactionType.REVENUE));

        header.getChildren().addAll(new VBox(4, title, sub), sp, expBtn, revBtn);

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
                refreshData();
            });
            pButtons.add(b);
            periodRow.getChildren().add(b);
        }

        netProfitVal = new Label("0 ₺");
        yieldRevVal = new Label("0 ₺");
        tradeVal = new Label("0 ₺");
        stockCostVal = new Label("0 ₺");

        HBox cards = new HBox(12,
                statCard("Net Profitability", netProfitVal, "Sales vs. expenses", "#4ade80"),
                statCard("Milk & Yield Revenue", yieldRevVal, "Milk, eggs & farm yield", "#ffffff"),
                statCard("Livestock Trade", tradeVal, "Livestock sold vs. bought", "#4ade80"),
                statCard("Stock Replenishment", stockCostVal, "Feeds, meds & fuel", "#f87171")
        );
        for (var n : cards.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        Label tableTitle = new Label("REVENUE & COST BREAKDOWN");
        tableTitle.getStyleClass().add("section-title");

        TableView<Transaction> table = new TableView<>(visibleTx);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        TableColumn<Transaction, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDate().format(fmt)));
        dateCol.setMaxWidth(120);

        TableColumn<Transaction, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory().toString()));

        TableColumn<Transaction, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescription()));

        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getType().toString()));
        typeCol.setMaxWidth(110);
        typeCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String t, boolean empty) {
                super.updateItem(t, empty);
                if (empty || t == null) {
                    setGraphic(null);
                    return;
                }
                Label b = new Label(t);
                b.getStyleClass().addAll("badge", "Revenue".equals(t) ? "badge-green" : "badge-orange");
                setGraphic(b);
            }
        });

        TableColumn<Transaction, String> amtCol = new TableColumn<>("Amount");
        amtCol.setCellValueFactory(d -> {
            Transaction tx = d.getValue();
            String prefix = tx.isRevenue() ? "+" : "-";
            return new SimpleStringProperty(String.format("%s%,.0f ₺", prefix, tx.getAmount()));
        });
        amtCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(val);
                    setStyle(val.startsWith("+")
                            ? "-fx-text-fill: #4ade80; -fx-font-weight: bold;"
                            : "-fx-text-fill: #f87171; -fx-font-weight: bold;");
                }
            }
        });

        TableColumn<Transaction, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().toString()));
        statusCol.setMaxWidth(115);
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String st, boolean empty) {
                super.updateItem(st, empty);
                if (empty || st == null) {
                    setGraphic(null);
                    return;
                }
                Label b = new Label(st);
                b.getStyleClass().addAll("badge", "Completed".equals(st) ? "badge-green" : "badge-orange");
                setGraphic(b);
            }
        });

        table.getColumns().addAll(dateCol, catCol, descCol, typeCol, amtCol, statusCol);
        tableCard.getChildren().addAll(tableTitle, table);

        getChildren().addAll(header, periodRow, cards, tableCard);
    }

    private VBox statCard(String title, Label valueLabel, String sub, String colorHex) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        Label t = new Label(title);
        t.getStyleClass().add("field-label");
        valueLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
        Label s = new Label(sub);
        s.getStyleClass().add("page-subtitle");
        card.getChildren().addAll(t, valueLabel, s);
        return card;
    }

    private void refreshData() {
        LocalDate cutoff = LocalDate.now().minusDays(selectedDays);
        LocalDate today = LocalDate.now();
        List<Transaction> list = ctx.getFarmData().getTransactions().stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.COMPLETED)
                .filter(tx -> !tx.getDate().isBefore(cutoff) && !tx.getDate().isAfter(today))
                .sorted((a, b) -> b.getDate().compareTo(a.getDate()))
                .collect(Collectors.toList());
        visibleTx.setAll(list);

        double net = ctx.getFarmData().calculateNetProfit(selectedDays);
        double yieldRev = list.stream()
                .filter(tx -> tx.getCategory() == TxCategory.MILK_SOLD
                        || tx.getCategory() == TxCategory.EGG_POULTRY_SALES
                        || tx.getCategory() == TxCategory.OTHER_FARM_YIELD)
                .filter(Transaction::isRevenue)
                .mapToDouble(Transaction::getAmount).sum();
        double livestockTrade = list.stream()
                .filter(tx -> tx.getCategory() == TxCategory.LIVESTOCK_SOLD
                        || tx.getCategory() == TxCategory.LIVESTOCK_BOUGHT)
                .mapToDouble(Transaction::getSignedAmount).sum();
        double stockReplenish = list.stream()
                .filter(tx -> tx.getCategory() == TxCategory.STOCK_PURCHASE
                        || tx.getCategory() == TxCategory.MEDS_VACCINES
                        || tx.getCategory() == TxCategory.EQUIPMENT_FUEL)
                .mapToDouble(Transaction::getSignedAmount).sum();

        netProfitVal.setText(String.format("%+,.0f ₺", net));
        yieldRevVal.setText(String.format("%,.0f ₺", yieldRev));
        tradeVal.setText(String.format("%+,.0f ₺", livestockTrade));
        stockCostVal.setText(String.format("%+,.0f ₺", stockReplenish));
    }

    private void openTransactionModal(TransactionType fixedType) {
        boolean isRev = fixedType == TransactionType.REVENUE;
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle(isRev ? "Add Revenue / Income" : "Add Expense / Cost");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label(isRev ? "ADD REVENUE / INCOME" : "ADD EXPENSE / COST");
        title.getStyleClass().add("page-title");

        DatePicker datePicker = new DatePicker(LocalDate.now());
        datePicker.setMaxWidth(Double.MAX_VALUE);

        List<TxCategory> cats = isRev
                ? List.of(TxCategory.LIVESTOCK_SOLD, TxCategory.MILK_SOLD, TxCategory.EGG_POULTRY_SALES, TxCategory.OTHER_FARM_YIELD)
                : List.of(TxCategory.STOCK_PURCHASE, TxCategory.MEDS_VACCINES, TxCategory.LIVESTOCK_BOUGHT, TxCategory.EQUIPMENT_FUEL);

        ComboBox<TxCategory> catBox = new ComboBox<>(FXCollections.observableArrayList(cats));
        catBox.setValue(cats.get(0));
        catBox.setMaxWidth(Double.MAX_VALUE);

        TextField descField = new TextField();
        descField.setPromptText(isRev ? "e.g., Weekly Milk Contract (1,200 L)" : "e.g., Bulk Feed Restocking (Abalı Feed)");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount (₺)");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");

        ToggleGroup statusGroup = new ToggleGroup();
        RadioButton compRb = new RadioButton("Completed");
        compRb.setToggleGroup(statusGroup);
        compRb.setSelected(true);
        RadioButton pendRb = new RadioButton("Pending");
        pendRb.setToggleGroup(statusGroup);
        HBox statusRow = new HBox(16, compRb, pendRb);

        Label autoType = new Label(fixedType + " (Auto-Assigned)");
        autoType.getStyleClass().addAll("badge", isRev ? "badge-green" : "badge-red");

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button(isRev ? "Save Revenue" : "Save Expense");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                if (descField.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Description is required.");
                }
                if (datePicker.getValue() == null) {
                    throw new IllegalArgumentException("Transaction date is required.");
                }
                double amt = InputValidation.parsePositiveDouble(amountField.getText(), "Amount");
                Transaction tx = new Transaction(
                        datePicker.getValue(),
                        catBox.getValue(),
                        descField.getText().trim(),
                        fixedType,
                        amt,
                        compRb.isSelected() ? TransactionStatus.COMPLETED : TransactionStatus.PENDING
                );
                ctx.getFarmData().addTransaction(tx);
                ctx.recordAudit("Created", "Transaction", tx.getDate().toString(),
                        tx.getType() + " " + tx.getCategory() + " " + tx.getAmount());
                if (!ctx.save()) return;
                refreshData();
                modal.close();
            } catch (IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Transaction Date", datePicker),
                field(isRev ? "Revenue Category" : "Expense Category", catBox),
                field("Description", descField),
                field(isRev ? "Revenue Amount (₺)" : "Expense Amount (₺)", amountField),
                errorLabel,
                statusRow,
                autoType,
                footer);

        Scene scene = new Scene(root, 450, 470);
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
