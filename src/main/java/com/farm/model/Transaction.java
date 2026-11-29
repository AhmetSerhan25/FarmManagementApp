package com.farm.model;

import java.time.LocalDate;

public class Transaction {
    private LocalDate date;
    private TxCategory category;
    private String description;
    private TransactionType type;
    private double amount;
    private TransactionStatus status;

    public Transaction(LocalDate date, TxCategory category, String description,
                       TransactionType type, double amount, TransactionStatus status) {
        if (category == null || description == null || description.isBlank()
                || type == null || status == null || !Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("A category, description, type, status, and positive finite amount are required.");
        }
        this.date = (date != null) ? date : LocalDate.now();
        this.category = category;
        this.description = description;
        this.type = type;
        this.amount = amount;
        this.status = status;
    }

    public boolean isRevenue() {
        return type == TransactionType.REVENUE;
    }

    public boolean isCompleted() {
        return status == TransactionStatus.COMPLETED;
    }

    public double getSignedAmount() {
        return isRevenue() ? amount : -amount;
    }

    public LocalDate getDate() { return date; }
    public TxCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public TransactionType getType() { return type; }
    public double getAmount() { return amount; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
}
