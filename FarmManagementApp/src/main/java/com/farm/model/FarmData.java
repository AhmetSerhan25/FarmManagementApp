package com.farm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FarmData {
    private List<Animal> animals = new ArrayList<>();
    private List<Zone> zones = new ArrayList<>();
    private List<InventoryItem> inventory = new ArrayList<>();
    private List<Treatment> treatments = new ArrayList<>();
    private List<Protocol> protocols = new ArrayList<>();
    private List<Transaction> transactions = new ArrayList<>();
    private List<User> users = new ArrayList<>();
    private List<Duty> duties = new ArrayList<>();
    private List<Task> tasks = new ArrayList<>();
    private List<Alert> alerts = new ArrayList<>();
    private List<TreatmentPlan> treatmentPlans = new ArrayList<>();
    private List<AuditEvent> auditEvents = new ArrayList<>();
    private List<ProductionRecord> productionRecords = new ArrayList<>();
    private List<FeedIssueRecord> feedIssueRecords = new ArrayList<>();

    private int taskCounter = 1;
    private int alertCounter = 1;
    private int userCounter = 1;
    private boolean defaultAccountPasswordsInitialized;

    private transient AutomationEngine engine;

    public FarmData() {
        this.engine = new AutomationEngine(this);
    }

    public void rebuildReferences() {
        if (animals == null) animals = new ArrayList<>();
        if (zones == null) zones = new ArrayList<>();
        if (inventory == null) inventory = new ArrayList<>();
        if (treatments == null) treatments = new ArrayList<>();
        if (protocols == null) protocols = new ArrayList<>();
        if (transactions == null) transactions = new ArrayList<>();
        if (users == null) users = new ArrayList<>();
        if (duties == null) duties = new ArrayList<>();
        if (tasks == null) tasks = new ArrayList<>();
        if (alerts == null) alerts = new ArrayList<>();
        if (treatmentPlans == null) treatmentPlans = new ArrayList<>();
        if (auditEvents == null) auditEvents = new ArrayList<>();
        if (productionRecords == null) productionRecords = new ArrayList<>();
        if (feedIssueRecords == null) feedIssueRecords = new ArrayList<>();

        if (this.engine == null) {
            this.engine = new AutomationEngine(this);
        } else {
            this.engine.setFarmData(this);
        }

        // Rebuild transient Zone <-> Animal lists cleanly from FarmData.animals
        for (Zone z : zones) {
            z.getAnimals().clear();
            z.setFeedItem(findInventoryItemByName(z.getFeedItem() == null ? null : z.getFeedItem().getItemName()));
        }
        for (Protocol protocol : protocols) {
            protocol.setDefaultMed(findInventoryItemByName(
                    protocol.getDefaultMed() == null ? null : protocol.getDefaultMed().getItemName()));
        }
        for (Animal a : animals) {
            if (a.getCurrentZoneName() != null) {
                Zone z = findZoneByName(a.getCurrentZoneName());
                if (z != null) {
                    z.addAnimal(a);
                }
            }
        }
        for (Treatment treatment : treatments) {
            treatment.setAnimal(findAnimalByTag(treatment.getAnimal() == null ? null : treatment.getAnimal().getTagId()));
            treatment.setAssignedMed(findInventoryItemByName(
                    treatment.getAssignedMed() == null ? null : treatment.getAssignedMed().getItemName()));
        }
        for (Duty duty : duties) {
            duty.setAssignedUser(findUserById(duty.getAssignedUser() == null ? null : duty.getAssignedUser().getUserId()));
            List<Zone> areas = duty.getResponsibleAreas().stream()
                    .filter(java.util.Objects::nonNull)
                    .map(area -> findZoneByName(area.getName()))
                    .filter(java.util.Objects::nonNull)
                    .toList();
            duty.setResponsibleAreas(areas);
        }
        for (Task task : tasks) {
            task.setAssignedTo(findUserById(task.getAssignedTo() == null ? null : task.getAssignedTo().getUserId()));
            task.setRelatedItem(findInventoryItemByName(
                    task.getRelatedItem() == null ? null : task.getRelatedItem().getItemName()));
        }
        for (TreatmentPlan plan : treatmentPlans) {
            Protocol protocol = findProtocolByName(
                    plan.getProtocol() == null ? null : plan.getProtocol().getProtocolName());
            plan.rebuildReferences(
                    findAnimalByTag(plan.getAnimal() == null ? null : plan.getAnimal().getTagId()),
                    protocol,
                    findUserById(plan.getAssignedTo() == null ? null : plan.getAssignedTo().getUserId()));
        }
    }

    public void logTreatment(Treatment t) {
        if (t == null) return;
        t.executeTreatment();
        treatments.add(t);
        if (t.getAssignedMed() != null) {
            getEngine().onStockChanged(t.getAssignedMed());
        }
        getEngine().onTreatmentLogged(t);
    }

    public void adjustInventory(InventoryItem i, double qty, boolean isAdd) {
        if (i == null) return;
        i.adjustStock(qty, isAdd);
        getEngine().onStockChanged(i);
    }

    public void addTransaction(Transaction tx) {
        if (tx != null) {
            transactions.add(tx);
        }
    }

    public TreatmentPlan startTreatmentPlan(Animal animal, Protocol protocol, User assignedTo,
                                            java.time.LocalDateTime startedAt) {
        if (animal == null || protocol == null || assignedTo == null || startedAt == null) {
            throw new IllegalArgumentException("Animal, protocol, assignee, and start time are required.");
        }
        boolean alreadyActive = treatmentPlans.stream().anyMatch(plan ->
                plan.isActive() && plan.getAnimal() == animal && plan.getProtocol() == protocol);
        if (alreadyActive) {
            throw new IllegalArgumentException("An active plan already exists for this animal and protocol.");
        }
        int nextId = treatmentPlans.stream().mapToInt(TreatmentPlan::getPlanId).max().orElse(0) + 1;
        TreatmentPlan plan = new TreatmentPlan(nextId, animal, protocol, assignedTo, startedAt);
        treatmentPlans.add(plan);
        getEngine().generateTreatmentTasks(startedAt);
        return plan;
    }

    public void completeTask(Task task, User actor, java.time.LocalDateTime completedAt) {
        if (task == null || task.getStatus() == TaskStatus.COMPLETED
                || task.getStatus() == TaskStatus.REJECTED) return;
        if (actor == null || (actor.getRole() != Role.ADMIN
                && (task.getAssignedTo() == null
                || !task.getAssignedTo().getUserId().equals(actor.getUserId())))) {
            throw new SecurityException("You are not authorized to complete this task.");
        }
        if (task.getType() == TaskType.AUTO_ORDER) {
            throw new IllegalStateException("Purchase orders must be received using the Receive action.");
        }
        if (completedAt == null) throw new IllegalArgumentException("Completion time is required.");
        if (task.getTreatmentPlanId() != null) {
            TreatmentPlan plan = treatmentPlans.stream()
                    .filter(candidate -> candidate.getPlanId() == task.getTreatmentPlanId())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("The treatment plan for this task no longer exists."));
            if (plan.getPendingTaskId() != task.getTaskId()) {
                throw new IllegalStateException("This treatment dose is no longer pending.");
            }
            Protocol protocol = plan.getProtocol();
            Treatment treatment = new Treatment(
                    plan.getAnimal(),
                    protocol.getTargetDiagnosis(),
                    HealthStatus.ILLNESS,
                    protocol.getDefaultMed(),
                    protocol.getDosageMl(),
                    protocol.isAutoQuarantine(),
                    completedAt.toLocalDate()
            );
            logTreatment(treatment);
            plan.completeDose(completedAt);
        }
        task.markCompleted(completedAt);
    }

    public void receivePurchaseOrder(Task task, User actor, java.time.LocalDateTime receivedAt) {
        if (actor == null || actor.getRole() != Role.ADMIN) {
            throw new SecurityException("Only an administrator can receive a purchase order.");
        }
        if (task == null || task.getType() != TaskType.AUTO_ORDER
                || task.getStatus() != TaskStatus.APPROVED || task.getRelatedItem() == null
                || task.getOrderQuantity() <= 0 || task.getOrderSupplier() == null
                || task.getOrderSupplier().isBlank() || receivedAt == null) {
            throw new IllegalStateException("This purchase order is not approved or is missing order details.");
        }
        task.getRelatedItem().adjustStock(task.getOrderQuantity(), true);
        getEngine().onStockChanged(task.getRelatedItem());
        task.markCompleted(receivedAt);
    }

    public void addProductionRecord(ProductionRecord record) {
        if (record == null) throw new IllegalArgumentException("Production record is required.");
        productionRecords.add(record);
    }

    public void logFeedIssue(Zone zone, InventoryItem feedItem, double quantity,
                             java.time.LocalDateTime issuedAt, String recordedBy) {
        if (zone == null || feedItem == null || feedItem.getCategory() != ItemCategory.FEED) {
            throw new IllegalArgumentException("Select a zone and a feed inventory item.");
        }
        if (!Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("Feed quantity must be a positive finite number.");
        }
        if (feedItem.getInStock() < quantity) {
            throw new IllegalStateException("Insufficient feed stock for this issue.");
        }
        feedItem.adjustStock(quantity, false);
        feedIssueRecords.add(new FeedIssueRecord(
                issuedAt, zone.getName(), feedItem.getItemName(), quantity,
                feedItem.getUnit().getSymbol(), recordedBy));
        getEngine().onStockChanged(feedItem);
    }

    public List<Task> getTasksFor(User u) {
        if (u == null) return new ArrayList<>();
        if (u.getRole() == Role.ADMIN) {
            return new ArrayList<>(tasks);
        }
        return tasks.stream()
                .filter(t -> t.getAssignedTo() != null
                        && t.getAssignedTo().getUserId().equals(u.getUserId()))
                .collect(Collectors.toList());
    }

    public List<InventoryItem> getLowStockItems() {
        return inventory.stream()
                .filter(InventoryItem::isBelowThreshold)
                .collect(Collectors.toList());
    }

    public double calculateNetProfit(int days) {
        if (days < 0) throw new IllegalArgumentException("Period cannot be negative.");
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.minusDays(days);
        return transactions.stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.COMPLETED)
                .filter(tx -> !tx.getDate().isBefore(cutoff) && !tx.getDate().isAfter(today))
                .mapToDouble(Transaction::getSignedAmount)
                .sum();
    }

    public User authenticate(String username, String password) {
        if (username == null || password == null) return null;
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim()) && u.checkPassword(password)) {
                return u;
            }
        }
        return null;
    }

    public boolean initializeDefaultAccountPasswords() {
        if (defaultAccountPasswordsInitialized) return false;
        for (User user : users) {
            user.setPassword("1234");
        }
        defaultAccountPasswordsInitialized = true;
        return true;
    }

    public User findUserByUsername(String username) {
        if (username == null) return null;
        return users.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst()
                .orElse(null);
    }

    public User findUserByEmail(String emailAddress) {
        if (emailAddress == null) return null;
        return users.stream()
                .filter(u -> u.getEmailAddress() != null
                        && u.getEmailAddress().equalsIgnoreCase(emailAddress.trim()))
                .findFirst()
                .orElse(null);
    }

    private User findUserById(String userId) {
        if (userId == null) return null;
        return users.stream().filter(user -> user.getUserId().equals(userId)).findFirst().orElse(null);
    }

    private InventoryItem findInventoryItemByName(String itemName) {
        if (itemName == null) return null;
        return inventory.stream()
                .filter(item -> item.getItemName().equalsIgnoreCase(itemName))
                .findFirst()
                .orElse(null);
    }

    private Protocol findProtocolByName(String protocolName) {
        if (protocolName == null) return null;
        return protocols.stream()
                .filter(protocol -> protocol.getProtocolName().equalsIgnoreCase(protocolName))
                .findFirst()
                .orElse(null);
    }

    public User createUser(String fullName, String username, String password, Role role) {
        return createUser(fullName, username, null, password, role);
    }

    public User createUser(String fullName, String username, String emailAddress, String password, Role role) {
        String id = String.format("%03d", userCounter++);
        User newUser = switch (role) {
            case ADMIN -> new Admin(id, fullName, username, password);
            case VETERINARIAN -> new Veterinarian(id, fullName, username, password);
            case CATTLE_HANDLER -> new CattleHandler(id, fullName, username, password);
            case COOP_WORKER -> new CoopWorker(id, fullName, username, password);
        };
        newUser.setEmailAddress(emailAddress);
        users.add(newUser);
        return newUser;
    }

    public boolean deleteUser(User user) {
        if (user == null || user.getRole() == Role.ADMIN) {
            return false;
        }
        duties.removeIf(d -> d.getAssignedUser() != null
                && d.getAssignedUser().getUserId().equals(user.getUserId()));
        return users.remove(user);
    }

    public User getFirstAdmin() {
        return users.stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .findFirst()
                .orElse(null);
    }

    public Zone findZoneByName(String name) {
        return zones.stream()
                .filter(z -> z.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public Zone findQuarantineZone(Species species) {
        return zones.stream()
                .filter(z -> z.isQuarantine() && z.getAnimalType() == species)
                .findFirst()
                .orElseGet(() -> zones.stream().filter(Zone::isQuarantine).findFirst().orElse(null));
    }

    public Animal findAnimalByTag(String tagId) {
        return animals.stream()
                .filter(a -> a.getTagId().equalsIgnoreCase(tagId))
                .findFirst()
                .orElse(null);
    }

    public int nextTaskId() { return taskCounter++; }
    public int nextAlertId() { return alertCounter++; }

    public AutomationEngine getEngine() {
        if (engine == null) engine = new AutomationEngine(this);
        return engine;
    }

    public List<Animal> getAnimals() { return animals; }
    public List<Zone> getZones() { return zones; }
    public List<InventoryItem> getInventory() { return inventory; }
    public List<Treatment> getTreatments() { return treatments; }
    public List<Protocol> getProtocols() { return protocols; }
    public List<Transaction> getTransactions() { return transactions; }
    public List<User> getUsers() { return users; }
    public List<Duty> getDuties() { return duties; }
    public List<Task> getTasks() { return tasks; }
    public List<Alert> getAlerts() { return alerts; }
    public List<TreatmentPlan> getTreatmentPlans() { return treatmentPlans; }
    public List<AuditEvent> getAuditEvents() { return auditEvents; }
    public List<ProductionRecord> getProductionRecords() { return productionRecords; }
    public List<FeedIssueRecord> getFeedIssueRecords() { return feedIssueRecords; }
}
