package com.farm.persistence;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Properties;

public class EmailService {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final String serviceUrl;

    public EmailService() {
        this(loadServiceUrl());
    }

    EmailService(String serviceUrl) {
        this.serviceUrl = serviceUrl == null ? "" : serviceUrl.trim();
    }

    public boolean isConfigured() {
        try {
            URI uri = URI.create(serviceUrl);
            return uri.getHost() != null
                    && ("https".equalsIgnoreCase(uri.getScheme())
                    || ("http".equalsIgnoreCase(uri.getScheme())
                    && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public void sendVerificationCode(String recipient, String code) throws IOException, InterruptedException {
        if (!isConfigured()) {
            throw new IllegalStateException("The hosted email service URL is not configured.");
        }
        if (recipient == null || recipient.isBlank() || code == null || !code.matches("\\d{6}")) {
            throw new IllegalArgumentException("A recipient and six-digit verification code are required.");
        }

        String baseUrl = serviceUrl.endsWith("/") ? serviceUrl : serviceUrl + "/";
        URI endpoint = URI.create(baseUrl).resolve("api/reset-code");
        String requestBody = GSON.toJson(new ResetCodeRequest(recipient, code));
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != 202) {
            throw new IOException("The email service returned HTTP " + response.statusCode() + ".");
        }
    }

    private static String loadServiceUrl() {
        Properties properties = new Properties();
        try (InputStream input = EmailService.class.getResourceAsStream("/com/farm/persistence/email-service.properties")) {
            if (input == null) {
                throw new IllegalStateException("Email service configuration resource is missing.");
            }
            properties.load(input);
            return properties.getProperty("reset.api.url", "");
        } catch (IOException e) {
            throw new IllegalStateException("Email service configuration could not be read.", e);
        }
    }

    private record ResetCodeRequest(String recipient, String code) {}
}
