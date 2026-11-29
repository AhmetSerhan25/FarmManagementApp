package com.farm.persistence;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class EmailServiceTest {
    @Test
    void sendsResetCodeToHostedService() throws IOException, InterruptedException {
        AtomicReference<String> requestPath = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/reset-code", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(202, -1);
            exchange.close();
        });
        server.start();
        try {
            EmailService emailService = new EmailService("http://127.0.0.1:" + server.getAddress().getPort());

            assertTrue(emailService.isConfigured());
            emailService.sendVerificationCode("user@example.com", "042196");

            assertEquals("/api/reset-code", requestPath.get());
            assertTrue(requestBody.get().contains("\"recipient\":\"user@example.com\""));
            assertTrue(requestBody.get().contains("\"code\":\"042196\""));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsNonLocalHttpAndInvalidCodes() {
        assertFalse(new EmailService("http://example.com").isConfigured());
        EmailService localService = new EmailService("http://localhost:3000");

        assertThrows(IllegalArgumentException.class,
                () -> localService.sendVerificationCode("user@example.com", "invalid"));
    }
}
