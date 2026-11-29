package com.farm;

import com.farm.model.FarmData;
import com.farm.persistence.JsonDataStore;
import com.farm.ui.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class MainApp extends Application {
    private Stage primaryStage;
    private AppContext ctx;
    private Timeline automationTimer;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        Path dataPath = resolveDataPath();
        JsonDataStore store = new JsonDataStore(dataPath.toString());
        FarmData farmData;
        try {
            farmData = store.load();
        } catch (IOException e) {
            if (!store.hasBackup() || !confirmBackupRestore(stage, e.getMessage())) {
                showStartupError(stage, e.getMessage());
                return;
            }
            try {
                store.restoreBackup();
                farmData = store.load();
            } catch (IOException restoreError) {
                showStartupError(stage, restoreError.getMessage());
                return;
            }
        }
        farmData.initializeDefaultAccountPasswords();
        try {
            store.save(farmData);
        } catch (IOException e) {
            showStartupError(stage, e.getMessage());
            return;
        }

        this.ctx = new AppContext(farmData, store);
        this.ctx.setNavigationHandlers(
                this::showMainShell,
                this::showLogin,
                this::showResetPassword,
                this::showLogin
        );

        startBackgroundAutomation();

        stage.setTitle("Farm Management Application");
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        stage.setOnCloseRequest(e -> {
            if (automationTimer != null) automationTimer.stop();
            ctx.save();
        });

        showLogin();
        stage.show();
    }

    private boolean confirmBackupRestore(Stage stage, String loadError) {
        ButtonType restoreButton = new ButtonType("Restore Backup");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "The primary farm data could not be opened:\n" + loadError
                        + "\n\nA backup is available. Restoring it will preserve the damaged file separately.",
                restoreButton, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("Recover Farm Data");
        alert.setHeaderText("Farm data needs recovery.");
        return alert.showAndWait().filter(restoreButton::equals).isPresent();
    }

    private void showStartupError(Stage stage, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("Farm Data Error");
        alert.setHeaderText("The application could not safely open or save its data.");
        alert.setContentText(message);
        alert.showAndWait();
        Platform.exit();
    }

    private Path resolveDataPath() {
        String configuredPath = System.getProperty("farm.data.path");
        if (configuredPath != null && !configuredPath.isBlank()) {
            return Path.of(configuredPath).toAbsolutePath().normalize();
        }

        Path dataDirectory = Path.of(System.getProperty("user.home"), ".farm-management-app");
        Path dataFile = dataDirectory.resolve("farm_data.json");
        if (Files.exists(dataFile)) {
            return dataFile;
        }

        Path workingDirectory = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path legacyFile = workingDirectory.resolve("farm_data.json");
        if (Files.notExists(legacyFile) && workingDirectory.getParent() != null) {
            Path parentLegacyFile = workingDirectory.getParent().resolve("farm_data.json");
            if (Files.exists(parentLegacyFile)) {
                legacyFile = parentLegacyFile;
            }
        }
        if (Files.exists(legacyFile)) {
            return legacyFile;
        }
        return dataFile;
    }

    private void startBackgroundAutomation() {
        automationTimer = new Timeline(new KeyFrame(Duration.seconds(60), e -> {
            ctx.getFarmData().getEngine().generateDutyTasks(LocalDateTime.now());
            ctx.getFarmData().getEngine().generateTreatmentTasks(LocalDateTime.now());
            ctx.save();
        }));
        automationTimer.setCycleCount(Timeline.INDEFINITE);
        automationTimer.play();
    }

    private void showLogin() {
        setRoot(new LoginView(ctx));
    }

    private void showResetPassword() {
        setRoot(new ResetPasswordView(ctx));
    }

    private void showMainShell() {
        setRoot(new MainShell(ctx));
    }

    private void setRoot(Parent root) {
        if (primaryStage.getScene() == null) {
            Scene scene = new Scene(root, 1240, 760);
            URL css = getClass().getResource("/com/farm/ui/application.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            } else {
                System.err.println("Warning: application.css not found in classpath (/com/farm/ui/application.css)");
            }
            primaryStage.setScene(scene);
        } else {
            primaryStage.getScene().setRoot(root);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
