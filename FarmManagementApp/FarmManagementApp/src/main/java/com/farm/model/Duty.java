package com.farm.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Duty {
    private User assignedUser;
    private DutyType dutyType;
    private int repeatIntervalHours;
    private List<Zone> responsibleAreas;
    private LocalDateTime nextDue;

    public Duty(User assignedUser, DutyType dutyType, int repeatIntervalHours, LocalDateTime firstDue) {
        this.assignedUser = assignedUser;
        this.dutyType = dutyType;
        this.repeatIntervalHours = Math.max(1, repeatIntervalHours);
        this.responsibleAreas = new ArrayList<>();
        this.nextDue = (firstDue != null) ? firstDue : LocalDateTime.now();
    }

    public void assignArea(Zone z) {
        if (responsibleAreas == null) responsibleAreas = new ArrayList<>();
        if (z != null && !responsibleAreas.contains(z)) {
            responsibleAreas.add(z);
        }
    }

    public boolean isDue(LocalDateTime now) {
        return nextDue != null && !now.isBefore(nextDue);
    }

    public void markGenerated(LocalDateTime now) {
        this.nextDue = now.plusHours(repeatIntervalHours);
    }

    public User getAssignedUser() { return assignedUser; }
    public void setAssignedUser(User assignedUser) { this.assignedUser = assignedUser; }
    public DutyType getDutyType() { return dutyType; }
    public int getRepeatIntervalHours() { return repeatIntervalHours; }
    public List<Zone> getResponsibleAreas() {
        if (responsibleAreas == null) responsibleAreas = new ArrayList<>();
        return responsibleAreas;
    }
    public void setResponsibleAreas(List<Zone> responsibleAreas) {
        this.responsibleAreas = responsibleAreas == null ? new ArrayList<>() : new ArrayList<>(responsibleAreas);
    }
    public LocalDateTime getNextDue() { return nextDue; }
}
