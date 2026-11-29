package com.farm.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public abstract class User {
    private static final int PASSWORD_ITERATIONS = 210_000;
    private static final int PASSWORD_KEY_LENGTH = 256;
    private String userId;
    private String fullName;
    private String username;
    private String emailAddress;
    private String passwordHash;
    private String salt;
    private int passwordIterations;
    private Role role;

    public User(String userId, String fullName, String username, String rawPassword, Role role) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
        setPassword(rawPassword);
    }

    public void setPassword(String pw) {
        this.salt = generateSalt();
        this.passwordIterations = PASSWORD_ITERATIONS;
        this.passwordHash = derivePasswordHash(pw, this.salt, this.passwordIterations);
    }

    public boolean checkPassword(String pw) {
        if (pw == null || this.salt == null || this.passwordHash == null) {
            return false;
        }
        if (passwordIterations <= 0) {
            if (!MessageDigest.isEqual(
                    this.passwordHash.getBytes(StandardCharsets.UTF_8),
                    hashLegacyPassword(pw, this.salt).getBytes(StandardCharsets.UTF_8))) {
                return false;
            }
            setPassword(pw);
            return true;
        }
        if (passwordIterations > 1_000_000) return false;
        try {
            String candidateHash = derivePasswordHash(pw, salt, passwordIterations);
            return MessageDigest.isEqual(
                    Base64.getDecoder().decode(passwordHash),
                    Base64.getDecoder().decode(candidateHash));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String derivePasswordHash(String password, String salt, int iterations) {
        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = null;
        try {
            spec = new PBEKeySpec(passwordChars,
                    Base64.getDecoder().decode(salt), iterations, PASSWORD_KEY_LENGTH);
            byte[] hashed = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hashed);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Unable to hash password.", e);
        } finally {
            Arrays.fill(passwordChars, '\0');
            if (spec != null) spec.clearPassword();
        }
    }

    private String hashLegacyPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(md.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not found.", e);
        }
    }

    public abstract List<String> getAllowedScreens();

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmailAddress() { return emailAddress; }
    public void setEmailAddress(String emailAddress) { this.emailAddress = emailAddress; }
    public Role getRole() { return role; }

    @Override
    public String toString() {
        return userId + " - " + username + " (" + fullName + ")";
    }
}
