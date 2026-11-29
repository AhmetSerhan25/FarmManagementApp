package com.farm.model;

import java.time.LocalDateTime;

public class TreatmentPlan {
    private int planId;
    private Animal animal;
    private Protocol protocol;
    private User assignedTo;
    private LocalDateTime startedAt;
    private LocalDateTime nextDueAt;
    private int totalDoses;
    private int completedDoses;
    private int pendingTaskId;
    private boolean active;

    public TreatmentPlan(int planId, Animal animal, Protocol protocol, User assignedTo, LocalDateTime startedAt) {
        this.planId = planId;
        this.animal = animal;
        this.protocol = protocol;
        this.assignedTo = assignedTo;
        this.startedAt = startedAt;
        this.nextDueAt = startedAt;
        long courseHours = (long) protocol.getDurationDays() * 24;
        this.totalDoses = (int) Math.max(1,
                (courseHours + protocol.getFrequencyHours() - 1) / protocol.getFrequencyHours());
        this.active = true;
    }

    public boolean isDue(LocalDateTime now) {
        return active && pendingTaskId == 0 && nextDueAt != null && !now.isBefore(nextDueAt);
    }

    public void rebuildReferences(Animal animal, Protocol protocol, User assignedTo) {
        this.animal = animal;
        this.protocol = protocol;
        this.assignedTo = assignedTo;
    }

    public void markTaskScheduled(int taskId) {
        if (pendingTaskId != 0) {
            throw new IllegalStateException("A dose task is already pending for this plan.");
        }
        pendingTaskId = taskId;
    }

    public void completeDose(LocalDateTime administeredAt) {
        if (!active || pendingTaskId == 0) {
            throw new IllegalStateException("This treatment plan has no pending dose.");
        }
        completedDoses++;
        pendingTaskId = 0;
        if (completedDoses >= totalDoses) {
            active = false;
        } else {
            nextDueAt = administeredAt.plusHours(protocol.getFrequencyHours());
        }
    }

    public int getPlanId() { return planId; }
    public Animal getAnimal() { return animal; }
    public Protocol getProtocol() { return protocol; }
    public User getAssignedTo() { return assignedTo; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getNextDueAt() { return nextDueAt; }
    public int getTotalDoses() { return totalDoses; }
    public int getCompletedDoses() { return completedDoses; }
    public int getPendingTaskId() { return pendingTaskId; }
    public boolean isActive() { return active; }
}
