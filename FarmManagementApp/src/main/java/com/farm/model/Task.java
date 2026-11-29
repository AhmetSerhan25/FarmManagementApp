package com.farm.model;

import java.time.LocalDateTime;

public class Task {
    private int taskId;
    private String title;
    private TaskType type;
    private User assignedTo;
    private LocalDateTime dueTime;
    private LocalDateTime completedAt;
    private TaskStatus status;
    private InventoryItem relatedItem;
    private Integer treatmentPlanId;
    private String orderSupplier;
    private double orderQuantity;

    public Task(int taskId, String title, TaskType type, User assignedTo,
                LocalDateTime dueTime, TaskStatus status, InventoryItem relatedItem) {
        this.taskId = taskId;
        this.title = title;
        this.type = type;
        this.assignedTo = assignedTo;
        this.dueTime = dueTime;
        this.status = status;
        this.relatedItem = relatedItem;
    }

    public void approve() {
        if (status != TaskStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Only pending tasks can be approved.");
        }
        this.status = TaskStatus.APPROVED;
    }

    public void approvePurchaseOrder(String supplier, double quantity) {
        if (type != TaskType.AUTO_ORDER || status != TaskStatus.PENDING_APPROVAL
                || supplier == null || supplier.isBlank()
                || !Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("A supplier and positive finite order quantity are required.");
        }
        orderSupplier = supplier.trim();
        orderQuantity = quantity;
        status = TaskStatus.APPROVED;
    }

    public void reject() {
        if (type != TaskType.AUTO_ORDER || status != TaskStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Only pending purchase orders can be rejected.");
        }
        status = TaskStatus.REJECTED;
    }

    public void markCompleted() {
        markCompleted(LocalDateTime.now());
    }

    public void markCompleted(LocalDateTime completedAt) {
        if (completedAt == null) {
            throw new IllegalArgumentException("Completion time is required.");
        }
        this.status = TaskStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public boolean isOverdue(LocalDateTime now) {
        return status != TaskStatus.COMPLETED && status != TaskStatus.REJECTED
                && dueTime != null && now.isAfter(dueTime);
    }

    public int getTaskId() { return taskId; }
    public String getTitle() { return title; }
    public TaskType getType() { return type; }
    public User getAssignedTo() { return assignedTo; }
    public void setAssignedTo(User assignedTo) { this.assignedTo = assignedTo; }
    public LocalDateTime getDueTime() { return dueTime; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) {
        this.status = status;
        this.completedAt = status == TaskStatus.COMPLETED ? LocalDateTime.now() : null;
    }
    public InventoryItem getRelatedItem() { return relatedItem; }
    public void setRelatedItem(InventoryItem relatedItem) { this.relatedItem = relatedItem; }
    public Integer getTreatmentPlanId() { return treatmentPlanId; }
    public void setTreatmentPlanId(Integer treatmentPlanId) { this.treatmentPlanId = treatmentPlanId; }
    public String getOrderSupplier() { return orderSupplier; }
    public double getOrderQuantity() { return orderQuantity; }
}
