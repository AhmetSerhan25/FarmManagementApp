package com.farm.ui;

import com.farm.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainShell extends BorderPane {
    private final AppContext ctx;
    private final Map<String, Button> navButtons = new HashMap<>();
    private final StackPane contentArea = new StackPane();

    public MainShell(AppContext ctx) {
        this.ctx = ctx;
        setLeft(buildSidebar());
        contentArea.setPadding(new Insets(24));
        setCenter(contentArea);

        showScreen("Dashboard");
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(235);

        Label brand = new Label("FARM\nMANAGEMENT");
        brand.getStyleClass().add("brand-title");
        brand.setPadding(new Insets(0, 0, 16, 6));

        VBox navContainer = new VBox(6);
        User currentUser = ctx.getCurrentUser();
        List<String> allowedScreens = currentUser.getAllowedScreens();

        for (String screenName : allowedScreens) {
            String buttonLabel = screenName.equals("Dashboard") ? "Dashboard (Today)" : screenName;
            Button btn = new Button(buttonLabel);
            btn.getStyleClass().add("nav-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setOnAction(e -> showScreen(screenName));
            navButtons.put(screenName, btn);
            navContainer.getChildren().add(btn);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label userLabel = new Label(currentUser.getFullName() + " (" + currentUser.getRole().getDisplayName() + ")");
        userLabel.setStyle("-fx-text-fill: #e5e7eb; -fx-font-size: 13px; -fx-font-weight: bold;");
        userLabel.setPadding(new Insets(0, 0, 6, 6));

        Button logoutBtn = new Button("Log Out");
        logoutBtn.getStyleClass().add("btn-secondary");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setOnAction(e -> ctx.logout());

        VBox footer = new VBox(8, userLabel, logoutBtn);
        footer.setAlignment(Pos.BOTTOM_LEFT);

        sidebar.getChildren().addAll(brand, navContainer, spacer, footer);
        return sidebar;
    }

    public void showScreen(String screenName) {
        User currentUser = ctx.getCurrentUser();
        if (currentUser == null || !currentUser.getAllowedScreens().contains(screenName)) {
            return;
        }
        navButtons.forEach((name, btn) -> {
            btn.getStyleClass().remove("nav-button-active");
            if (name.equals(screenName)) {
                btn.getStyleClass().add("nav-button-active");
            }
        });

        Node view = switch (screenName) {
            case "Dashboard" -> new DashboardView(ctx);
            case "Livestock" -> new LivestockView(ctx);
            case "Inventory" -> new InventoryView(ctx);
            case "Rations" -> new RationsView(ctx);
            case "Veterinary" -> new VeterinaryView(ctx);
            case "Yield Analytics" -> new FinanceView(ctx);
            case "Staff & Admin" -> new StaffView(ctx);
            case "Audit Log" -> new AuditView(ctx);
            case "Production" -> new ProductionView(ctx);
            default -> new DashboardView(ctx);
        };

        contentArea.getChildren().setAll(view);
    }
}
