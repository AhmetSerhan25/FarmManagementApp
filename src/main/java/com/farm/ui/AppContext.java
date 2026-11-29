package com.farm.ui;

import com.farm.model.FarmData;
import com.farm.model.AuditEvent;
import com.farm.model.User;
import com.farm.persistence.DataStore;
import javafx.scene.control.Alert;

import java.io.IOException;
import java.time.LocalDateTime;

public class AppContext {
    private final FarmData farmData;
    private final DataStore dataStore;
    private User currentUser;

    private Runnable onLoginSuccess;
    private Runnable onLogout;
    private Runnable onShowResetPassword;
    private Runnable onBackToLogin;

    public AppContext(FarmData farmData, DataStore dataStore) {
        this.farmData = farmData;
        this.dataStore = dataStore;
    }

    public FarmData getFarmData() {
        return farmData;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public boolean save() {
        try {
            dataStore.save(farmData);
            return true;
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Save Failed");
            alert.setHeaderText("Farm data could not be saved.");
            alert.setContentText("Changes are only in memory and may be lost if the application closes.\n" + e.getMessage());
            alert.showAndWait();
            return false;
        }
    }

    public void recordAudit(String action, String entityType, String entityId, String details) {
        User actor = currentUser;
        farmData.getAuditEvents().add(new AuditEvent(
                LocalDateTime.now(),
                actor == null ? "system" : actor.getUserId(),
                actor == null ? "System" : actor.getFullName(),
                action,
                entityType,
                entityId,
                details
        ));
    }

    public void setNavigationHandlers(Runnable onLoginSuccess, Runnable onLogout,
                                      Runnable onShowResetPassword, Runnable onBackToLogin) {
        this.onLoginSuccess = onLoginSuccess;
        this.onLogout = onLogout;
        this.onShowResetPassword = onShowResetPassword;
        this.onBackToLogin = onBackToLogin;
    }

    public void navigateToMainApp() {
        if (onLoginSuccess != null) onLoginSuccess.run();
    }

    public void logout() {
        recordAudit("Logout", "Session", currentUser == null ? "" : currentUser.getUserId(), "");
        save();
        this.currentUser = null;
        if (onLogout != null) onLogout.run();
    }

    public void navigateToResetPassword() {
        if (onShowResetPassword != null) onShowResetPassword.run();
    }

    public void navigateToLogin() {
        if (onBackToLogin != null) onBackToLogin.run();
    }
}
