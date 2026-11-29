package com.farm.ui;

import com.farm.model.Role;
import com.farm.model.User;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.regex.Pattern;

public class StaffView extends VBox {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final AppContext ctx;
    private final ObservableList<User> masterUsers = FXCollections.observableArrayList();
    private TableView<User> table;

    public StaffView(AppContext ctx) {
        if (ctx.getCurrentUser() == null || ctx.getCurrentUser().getRole() != Role.ADMIN) {
            throw new SecurityException("Staff management is restricted to administrators.");
        }
        this.ctx = ctx;
        setSpacing(18);
        masterUsers.setAll(ctx.getFarmData().getUsers());
        buildUI();
    }

    private void buildUI() {
        Label accessTag = new Label("ADMIN ACCESS ONLY");
        accessTag.getStyleClass().add("admin-warning");

        Label title = new Label("STAFF & ADMIN MANAGEMENT");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Manage team members, accounts, and roles (Admin Access)");
        subtitle.getStyleClass().add("page-subtitle");

        Button topAssignBtn = new Button("+ Assign Duties");
        topAssignBtn.getStyleClass().add("btn-primary");
        topAssignBtn.setOnAction(e -> openAssignDutiesModal());

        VBox headerBox = new VBox(4, accessTag, title, subtitle);

        HBox body = new HBox(20);
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox leftPanel = buildTablePanel();
        HBox.setHgrow(leftPanel, Priority.ALWAYS);

        VBox rightPanel = buildCreateAccountPanel();
        rightPanel.setPrefWidth(310);
        rightPanel.setMinWidth(290);

        body.getChildren().addAll(leftPanel, rightPanel);
        getChildren().addAll(headerBox, topAssignBtn, body);
    }

    private VBox buildTablePanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label tableTitle = new Label("TEAM MEMBERS");
        tableTitle.getStyleClass().add("section-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        TextField searchField = new TextField();
        searchField.setPromptText("Search name, username, or role...");
        searchField.setPrefWidth(240);

        Button assignBtn = new Button("Assign Duties");
        assignBtn.getStyleClass().add("btn-secondary");
        assignBtn.setOnAction(e -> openAssignDutiesModal());

        toolbar.getChildren().addAll(tableTitle, spacer, searchField, assignBtn);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<User, String> idCol = new TableColumn<>("User ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUserId()));
        idCol.setMaxWidth(90);

        TableColumn<User, String> nameCol = new TableColumn<>("Full Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));

        TableColumn<User, String> userCol = new TableColumn<>("Username");
        userCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));

        TableColumn<User, String> emailCol = new TableColumn<>("Recovery Email");
        emailCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmailAddress() == null ? "Not set" : d.getValue().getEmailAddress()));

        TableColumn<User, String> roleCol = new TableColumn<>("Role / Tag");
        roleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole().getDisplayName()));
        roleCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String roleText, boolean empty) {
                super.updateItem(roleText, empty);
                if (empty || roleText == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(roleText);
                badge.getStyleClass().add("badge");
                switch (roleText) {
                    case "Admin" -> badge.getStyleClass().add("badge-red");
                    case "Veterinarian" -> badge.getStyleClass().add("badge-purple");
                    case "Coop Worker" -> badge.getStyleClass().add("badge-orange");
                    default -> badge.getStyleClass().add("badge-blue");
                }
                setGraphic(badge);
            }
        });

        TableColumn<User, String> actionCol = new TableColumn<>("Action");
        actionCol.setMinWidth(165);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button delBtn = new Button("Delete");
            private final Button emailBtn = new Button("Set Email");
            private final HBox actions = new HBox(6, emailBtn, delBtn);
            {
                delBtn.getStyleClass().add("btn-danger");
                delBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    if (ctx.getFarmData().deleteUser(u)) {
                        ctx.recordAudit("Deleted", "User", u.getUserId(), u.getUsername());
                        ctx.save();
                        masterUsers.setAll(ctx.getFarmData().getUsers());
                    }
                });
                emailBtn.getStyleClass().add("btn-secondary");
                emailBtn.setOnAction(e -> updateEmail(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    User u = getTableView().getItems().get(getIndex());
                    emailBtn.setText(u.getEmailAddress() == null ? "Set Email" : "Edit Email");
                    delBtn.setVisible(u.getRole() != Role.ADMIN);
                    delBtn.setManaged(u.getRole() != Role.ADMIN);
                    setGraphic(actions);
                }
            }
        });

        table.getColumns().addAll(idCol, nameCol, userCol, emailCol, roleCol, actionCol);

        FilteredList<User> filtered = new FilteredList<>(masterUsers, p -> true);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = (newVal == null) ? "" : newVal.toLowerCase().trim();
            filtered.setPredicate(u -> q.isEmpty()
                    || u.getFullName().toLowerCase().contains(q)
                    || u.getUsername().toLowerCase().contains(q)
                    || u.getRole().getDisplayName().toLowerCase().contains(q));
        });
        table.setItems(filtered);

        panel.getChildren().addAll(toolbar, table);
        return panel;
    }

    private VBox buildCreateAccountPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        Label formTitle = new Label("CREATE NEW ACCOUNT");
        formTitle.getStyleClass().add("section-title");

        TextField fullNameField = new TextField();
        fullNameField.setPromptText("Full Name");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        TextField emailField = new TextField();
        emailField.setPromptText("Recovery email address");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (at least 12 characters)");

        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(Role.CATTLE_HANDLER);
        roleBox.setMaxWidth(Double.MAX_VALUE);

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setStyle("-fx-font-size: 12px;");

        Button createBtn = new Button("+ Create Account");
        createBtn.getStyleClass().add("btn-primary");
        createBtn.setMaxWidth(Double.MAX_VALUE);
        createBtn.setOnAction(e -> {
            String fullName = fullNameField.getText().trim();
            String username = usernameField.getText().trim();
            String emailAddress = emailField.getText().trim();
            String password = passwordField.getText();
            Role role = roleBox.getValue();

            if (fullName.isEmpty() || username.isEmpty() || !isValidEmail(emailAddress) || password.length() < 12) {
                feedback.setText("Enter a valid email and all fields; password must be at least 12 characters.");
                feedback.setStyle("-fx-text-fill: #ef4444;");
                return;
            }
            if (ctx.getFarmData().findUserByUsername(username) != null) {
                feedback.setText("Username already exists.");
                feedback.setStyle("-fx-text-fill: #ef4444;");
                return;
            }
            if (ctx.getFarmData().findUserByEmail(emailAddress) != null) {
                feedback.setText("Email address is already assigned.");
                feedback.setStyle("-fx-text-fill: #ef4444;");
                return;
            }

            ctx.getFarmData().createUser(fullName, username, emailAddress, password, role);
            ctx.recordAudit("Created", "User", username, "Role: " + role.getDisplayName());
            if (!ctx.save()) return;
            masterUsers.setAll(ctx.getFarmData().getUsers());

            fullNameField.clear();
            usernameField.clear();
            emailField.clear();
            passwordField.clear();
            feedback.setText("Account created successfully!");
            feedback.setStyle("-fx-text-fill: #4ade80;");
        });

        panel.getChildren().addAll(
                formTitle,
                new VBox(4, label("Full Name"), fullNameField),
                new VBox(4, label("Username"), usernameField),
                new VBox(4, label("Recovery Email"), emailField),
                new VBox(4, label("Password"), passwordField),
                new VBox(4, label("Assigned Role / Tag"), roleBox),
                feedback,
                createBtn
        );
        return panel;
    }

    private Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private void updateEmail(User user) {
        TextInputDialog dialog = new TextInputDialog(user.getEmailAddress() == null ? "" : user.getEmailAddress());
        dialog.setTitle("Recovery Email");
        dialog.setHeaderText("Set the verified recovery address for " + user.getUsername());
        dialog.setContentText("Email address:");
        dialog.showAndWait().ifPresent(value -> {
            String emailAddress = value.trim();
            User existing = ctx.getFarmData().findUserByEmail(emailAddress);
            if (!isValidEmail(emailAddress)
                    || (existing != null && !existing.getUserId().equals(user.getUserId()))) {
                new Alert(Alert.AlertType.ERROR, "Enter a valid email that is not assigned to another account.").showAndWait();
                return;
            }
            String oldEmail = user.getEmailAddress();
            user.setEmailAddress(emailAddress);
            ctx.recordAudit("Updated recovery email", "User", user.getUserId(), "Recovery address changed.");
            if (ctx.save()) {
                masterUsers.setAll(ctx.getFarmData().getUsers());
            } else {
                user.setEmailAddress(oldEmail);
                ctx.getFarmData().getAuditEvents().remove(ctx.getFarmData().getAuditEvents().size() - 1);
            }
        });
    }

    private boolean isValidEmail(String emailAddress) {
        return EMAIL_PATTERN.matcher(emailAddress).matches();
    }

    private void openAssignDutiesModal() {
        AssignDutiesModal modal = new AssignDutiesModal(ctx);
        modal.showAndWait();
    }
}
