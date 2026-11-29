package com.farm.ui;

import com.farm.model.User;
import com.farm.persistence.EmailService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ResetPasswordView extends StackPane {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Instant> LAST_REQUESTS = new ConcurrentHashMap<>();
    private static final int MAX_ATTEMPTS = 5;
    private static final long CODE_LIFETIME_SECONDS = 600;
    private static final long REQUEST_COOLDOWN_SECONDS = 60;

    private final AppContext ctx;
    private final EmailService emailService = new EmailService();
    private String generatedCode;
    private User targetUser;
    private Instant codeExpiresAt;
    private int attemptsRemaining;

    public ResetPasswordView(AppContext ctx) {
        this.ctx = ctx;
        buildUI();
    }

    private void buildUI() {
        setStyle("-fx-background-color: #121314;");

        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setMaxWidth(440);
        card.setMaxHeight(460);
        card.setPadding(new Insets(30));

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("RESET PASSWORD");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label badge = new Label("Email Verification");
        badge.getStyleClass().addAll("badge", "badge-orange");
        header.getChildren().addAll(title, spacer, badge);

        Label subtitle = new Label("Enter your username or registered email. A code will be sent to the recovery address on file.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        Label userLabel = new Label("USERNAME OR REGISTERED EMAIL");
        userLabel.getStyleClass().add("field-label");
        TextField userField = new TextField();
        userField.setPromptText("Username or email");

        Label infoLabel = new Label("Verification codes expire after 10 minutes.");
        infoLabel.setStyle("-fx-background-color: #202427; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #9ca3af;");
        infoLabel.setMaxWidth(Double.MAX_VALUE);
        infoLabel.setWrapText(true);
        if (!emailService.isConfigured()) {
            infoLabel.setText("The hosted email service is not connected. Ask an administrator to configure its URL.");
            infoLabel.setStyle("-fx-background-color: #2b2418; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #fbbf24;");
        }

        VBox verifyBox = new VBox(10);
        TextField codeField = new TextField();
        codeField.setPromptText("6-digit verification code");
        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("New password (at least 12 characters)");
        Button confirmResetBtn = new Button("Update Password");
        confirmResetBtn.getStyleClass().add("btn-primary");
        confirmResetBtn.setMaxWidth(Double.MAX_VALUE);
        verifyBox.getChildren().addAll(codeField, newPassField, confirmResetBtn);
        verifyBox.setVisible(false);
        verifyBox.setManaged(false);

        HBox buttons = new HBox(12);
        Button backBtn = new Button("Back to Login");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(backBtn, Priority.ALWAYS);

        Button sendBtn = new Button("Send Code");
        sendBtn.getStyleClass().add("btn-primary");
        sendBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(sendBtn, Priority.ALWAYS);
        buttons.getChildren().addAll(backBtn, sendBtn);

        backBtn.setOnAction(e -> ctx.navigateToLogin());

        sendBtn.setOnAction(e -> {
            if (!emailService.isConfigured()) {
                showError(infoLabel, "The hosted email service URL is missing or invalid. Ask an administrator to configure the app.");
                return;
            }
            String identifier = userField.getText() == null ? "" : userField.getText().trim();
            if (identifier.isEmpty()) {
                showError(infoLabel, "Enter your username or registered email.");
                return;
            }

            String requestKey = identifier.toLowerCase();
            Instant now = Instant.now();
            Instant previousRequest = LAST_REQUESTS.get(requestKey);
            if (previousRequest != null
                    && now.isBefore(previousRequest.plusSeconds(REQUEST_COOLDOWN_SECONDS))) {
                showGenericResponse(infoLabel);
                return;
            }
            LAST_REQUESTS.put(requestKey, now);
            invalidateCode();

            User requestedUser = ctx.getFarmData().findUserByUsername(identifier);
            if (requestedUser == null) {
                requestedUser = ctx.getFarmData().findUserByEmail(identifier);
            }
            if (requestedUser == null || !hasText(requestedUser.getEmailAddress())) {
                targetUser = null;
                generatedCode = null;
                codeExpiresAt = null;
                verifyBox.setVisible(true);
                verifyBox.setManaged(true);
                showGenericResponse(infoLabel);
                return;
            }

            User recipientUser = requestedUser;
            String recipient = recipientUser.getEmailAddress();
            String code = String.format("%06d", RANDOM.nextInt(1_000_000));
            sendBtn.setDisable(true);
            infoLabel.setText("Sending verification email...");

            Task<Void> sendTask = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    emailService.sendVerificationCode(recipient, code);
                    return null;
                }
            };
            sendTask.setOnSucceeded(event -> {
                targetUser = recipientUser;
                generatedCode = code;
                codeExpiresAt = Instant.now().plusSeconds(CODE_LIFETIME_SECONDS);
                attemptsRemaining = MAX_ATTEMPTS;
                verifyBox.setVisible(true);
                verifyBox.setManaged(true);
                sendBtn.setDisable(false);
                showGenericResponse(infoLabel);
            });
            sendTask.setOnFailed(event -> {
                Throwable failure = sendTask.getException();
                System.err.println("Failed to send password reset email.");
                if (failure == null) {
                    System.err.println("The mail task failed without providing an exception.");
                } else {
                    failure.printStackTrace(System.err);
                }
                targetUser = null;
                generatedCode = null;
                codeExpiresAt = null;
                verifyBox.setVisible(true);
                verifyBox.setManaged(true);
                sendBtn.setDisable(false);
                showGenericResponse(infoLabel);
            });
            Thread worker = new Thread(sendTask, "password-reset-email");
            worker.setDaemon(true);
            worker.start();
        });

        confirmResetBtn.setOnAction(e -> {
            if (targetUser == null || generatedCode == null || codeExpiresAt == null
                    || Instant.now().isAfter(codeExpiresAt)) {
                invalidateCode();
                showError(infoLabel, "The code is invalid or expired. Request a new code.");
                return;
            }
            if (attemptsRemaining <= 0) {
                invalidateCode();
                showError(infoLabel, "Too many incorrect attempts. Request a new code.");
                return;
            }
            if (!generatedCode.equals(codeField.getText().trim())) {
                attemptsRemaining--;
                if (attemptsRemaining == 0) {
                    invalidateCode();
                    showError(infoLabel, "Too many incorrect attempts. Request a new code.");
                } else {
                    showError(infoLabel, "Incorrect code. Attempts remaining: " + attemptsRemaining);
                }
                return;
            }
            if (newPassField.getText().length() < 12) {
                showError(infoLabel, "Password must be at least 12 characters.");
                return;
            }

            targetUser.setPassword(newPassField.getText());
            if (ctx.save()) {
                invalidateCode();
                ctx.navigateToLogin();
            }
        });

        card.getChildren().addAll(header, subtitle, new VBox(6, userLabel, userField),
                infoLabel, verifyBox, buttons);
        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }

    private void invalidateCode() {
        generatedCode = null;
        targetUser = null;
        codeExpiresAt = null;
        attemptsRemaining = 0;
    }

    private void showGenericResponse(Label label) {
        label.setText("If a matching account has a recovery email, a code will arrive shortly. If no email arrives, contact an administrator.");
        label.setStyle("-fx-background-color: #16261d; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #4ade80;");
    }

    private void showError(Label label, String message) {
        label.setText(message);
        label.setStyle("-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;");
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
