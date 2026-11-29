package com.farm.model;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

public class AutomationEngine {
    private transient FarmData farmData;

    public AutomationEngine(FarmData farmData) {
        this.farmData = farmData;
    }

    public void setFarmData(FarmData farmData) {
        this.farmData = farmData;
    }

    public void onStockChanged(InventoryItem i) {
        if (i == null || farmData == null) return;
        i.recalculateStatus();

        if (i.getStatus() == StockStatus.CRITICAL) {
            createAlert("Critical Stock Alert: " + i.getItemName() + " (" + i.getFormattedStock() + ")", Severity.CRITICAL);
            createAutoOrderTask(i);
        } else if (i.getStatus() == StockStatus.LOW_STOCK) {
            createAlert("Supply Level Alert: " + i.getItemName() + " stock below threshold", Severity.WARNING);
            createAutoOrderTask(i);
        }
    }

    public void onTreatmentLogged(Treatment t) {
        if (t == null || farmData == null) return;

        if (t.isQuarantined() && t.getAnimal() != null) {
            Zone quarantineZone = farmData.findQuarantineZone(t.getAnimal().getSpecies());
            if (!t.getAnimal().isQuarantined()
                    && (quarantineZone == null || !t.getAnimal().moveToZone(quarantineZone))) {
                createAlert("Quarantine required but no compatible space is available for animal "
                        + t.getAnimal().getTagId(), Severity.CRITICAL);
            }
            createAlert("Quarantine Active: Animal " + t.getAnimal().getTagId()
                    + " isolated (" + t.getDiagnosis() + ")", Severity.WARNING);
        }

        if (t.getHealthStatus() == HealthStatus.CRITICAL && t.getAnimal() != null) {
            createAlert("Critical Health Case: Animal " + t.getAnimal().getTagId()
                    + " diagnosed with " + t.getDiagnosis(), Severity.CRITICAL);
        }
    }

    public void generateDutyTasks(LocalDateTime now) {
        if (farmData == null) return;
        for (Duty duty : farmData.getDuties()) {
            if (duty.isDue(now)) {
                String areas = duty.getResponsibleAreas().stream()
                        .map(Zone::getName)
                        .collect(Collectors.joining(", "));
                String title = duty.getDutyType() + (areas.isEmpty() ? "" : " - " + areas);

                TaskType taskType = mapDutyToTaskType(duty.getDutyType());
                Task task = new Task(
                        farmData.nextTaskId(),
                        title,
                        taskType,
                        duty.getAssignedUser(),
                        now.plusHours(duty.getRepeatIntervalHours()),
                        TaskStatus.SCHEDULED,
                        null
                );
                farmData.getTasks().add(task);
                duty.markGenerated(now);
            }
        }
    }

    public void generateTreatmentTasks(LocalDateTime now) {
        if (farmData == null) return;
        for (TreatmentPlan plan : farmData.getTreatmentPlans()) {
            if (!plan.isDue(now)) continue;
            Task task = new Task(
                    farmData.nextTaskId(),
                    "Treatment dose - " + plan.getAnimal().getTagId()
                            + " (" + plan.getProtocol().getProtocolName() + ")",
                    TaskType.MEDICAL,
                    plan.getAssignedTo(),
                    plan.getNextDueAt(),
                    TaskStatus.SCHEDULED,
                    plan.getProtocol().getDefaultMed()
            );
            task.setTreatmentPlanId(plan.getPlanId());
            farmData.getTasks().add(task);
            plan.markTaskScheduled(task.getTaskId());
        }
    }

    public Alert createAlert(String msg, Severity s) {
        Alert alert = new Alert(farmData.nextAlertId(), msg, s);
        farmData.getAlerts().add(alert);
        return alert;
    }

    public Task createAutoOrderTask(InventoryItem i) {
        boolean alreadyExists = farmData.getTasks().stream().anyMatch(t ->
                t.getType() == TaskType.AUTO_ORDER
                        && (t.getStatus() == TaskStatus.PENDING_APPROVAL
                        || t.getStatus() == TaskStatus.APPROVED)
                        && t.getRelatedItem() != null
                        && t.getRelatedItem().getItemName().equalsIgnoreCase(i.getItemName()));

        if (alreadyExists) return null;

        User admin = farmData.getFirstAdmin();
        Task task = new Task(
                farmData.nextTaskId(),
                i.getItemName() + " Stock Reorder Approval",
                TaskType.AUTO_ORDER,
                admin,
                LocalDateTime.now().plusHours(24),
                TaskStatus.PENDING_APPROVAL,
                i
        );
        farmData.getTasks().add(task);
        return task;
    }

    private TaskType mapDutyToTaskType(DutyType dutyType) {
        return switch (dutyType) {
            case FEEDING -> TaskType.FEEDING;
            case BIOSECURITY -> TaskType.BIOSECURITY;
            case MAINTENANCE -> TaskType.MAINTENANCE;
            default -> TaskType.MEDICAL;
        };
    }
}
