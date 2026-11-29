package com.farm.persistence;

import com.farm.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SeedDataFactory {
    public static FarmData createDefaultFarmData() {
        FarmData data = new FarmData();

        // Users (default password: 1234)
        User admin = data.createUser("Gökmen", "gokmen", "1234", Role.ADMIN);
        User vet = data.createUser("Alper Vet", "alper_vet", "1234", Role.VETERINARIAN);
        User coop = data.createUser("Kemal", "kemal", "1234", Role.COOP_WORKER);
        User handler = data.createUser("Ahmet Sığır", "ahmet_sigir", "1234", Role.CATTLE_HANDLER);

        // Inventory
        InventoryItem abaliFeed = new InventoryItem("Abalı Feed", ItemCategory.FEED, UnitType.KG, 34800, 5000);
        InventoryItem diesel = new InventoryItem("Diesel (Mazot)", ItemCategory.FUEL, UnitType.L, 29800, 3000);
        InventoryItem meloxicam = new InventoryItem("Bavet Meloxicam", ItemCategory.MEDICATION, UnitType.ML, 7985, 1000);
        InventoryItem cornMeal = new InventoryItem("Corn Meal", ItemCategory.FEED, UnitType.KG, 5004, 6000);
        InventoryItem ademin = new InventoryItem("Ademin", ItemCategory.MEDICATION, UnitType.ML, 200, 500);
        data.getInventory().add(abaliFeed);
        data.getInventory().add(diesel);
        data.getInventory().add(meloxicam);
        data.getInventory().add(cornMeal);
        data.getInventory().add(ademin);

        // Zones / Paddocks
        Zone p13 = new Zone("Paddock 13", Species.CATTLE, ZoneKind.PADDOCK, 50, 12.0, 28.0, abaliFeed, false);
        Zone p3 = new Zone("Paddock 3", Species.CATTLE, ZoneKind.PADDOCK, 40, 9.5, 24.5, abaliFeed, false);
        Zone coop1 = new Zone("Coop 1 (Poultry)", Species.POULTRY, ZoneKind.COOP, 100, 0.2, 0.5, cornMeal, false);
        Zone quarantine = new Zone("Quarantine Ward", Species.CATTLE, ZoneKind.BARN, 15, 10.0, 25.0, abaliFeed, true);
        data.getZones().add(p13);
        data.getZones().add(p3);
        data.getZones().add(coop1);
        data.getZones().add(quarantine);

        // Animals
        Animal a1 = new Animal("0077", Species.CATTLE, "Simmental", Sex.MALE, LocalDate.of(2024, 5, 10), 570, 560, Purpose.MEAT, p13);
        Animal a2 = new Animal("4023", Species.CATTLE, "Simmental", Sex.MALE, LocalDate.of(2024, 8, 1), 550, 600, Purpose.MEAT, p13);
        Animal a3 = new Animal("9919", Species.CATTLE, "Holstein", Sex.FEMALE, LocalDate.of(2023, 3, 15), 480, 0, Purpose.DAIRY, p3);
        Animal a4 = new Animal("1234", Species.CATTLE, "Simmental", Sex.FEMALE, LocalDate.of(2024, 1, 20), 420, 0, Purpose.BREEDING, p3);
        data.getAnimals().add(a1);
        data.getAnimals().add(a2);
        data.getAnimals().add(a3);
        data.getAnimals().add(a4);

        // Sample Protocol
        Protocol respProto = new Protocol("Standard Respiratory Care", DiagnosisType.RESPIRATORY, meloxicam, 25, 12, 5, true);
        data.getProtocols().add(respProto);

        // Sample Tasks
        data.getTasks().add(new Task(data.nextTaskId(), "TR 16 0043 Entry Vaccination", TaskType.BIOSECURITY, vet, LocalDateTime.now().plusHours(4), TaskStatus.IN_PROGRESS, null));
        data.getTasks().add(new Task(data.nextTaskId(), "Paddock 13 Morning Feed", TaskType.FEEDING, handler, LocalDateTime.now().plusHours(2), TaskStatus.SCHEDULED, abaliFeed));

        // Trigger stock automation for low/critical items
        data.getEngine().onStockChanged(cornMeal);
        data.getEngine().onStockChanged(ademin);

        // Sample Transactions
        data.addTransaction(new Transaction(LocalDate.now().minusDays(2), TxCategory.LIVESTOCK_SOLD, "TR 838248828 (386 kg)", TransactionType.REVENUE, 1386000, TransactionStatus.COMPLETED));
        data.addTransaction(new Transaction(LocalDate.now().minusDays(5), TxCategory.STOCK_PURCHASE, "Bulk Feed Restocking (Abalı Feed)", TransactionType.EXPENSE, 45000, TransactionStatus.COMPLETED));
        data.addTransaction(new Transaction(LocalDate.now().minusDays(5), TxCategory.MILK_SOLD, "Weekly Milk Contract (1,200 L)", TransactionType.REVENUE, 142400, TransactionStatus.COMPLETED));
        data.addTransaction(new Transaction(LocalDate.now().minusDays(8), TxCategory.MEDS_VACCINES, "Medicine & Quarantine Supplies", TransactionType.EXPENSE, 145000, TransactionStatus.COMPLETED));
        data.addTransaction(new Transaction(LocalDate.now().minusDays(12), TxCategory.LIVESTOCK_BOUGHT, "TR 1234556789 purchase (Besi)", TransactionType.EXPENSE, 170000, TransactionStatus.COMPLETED));

        // Sample Duty
        Duty d1 = new Duty(vet, DutyType.ROUTINE_SUPERVISION, 12, LocalDateTime.now().plusHours(12));
        d1.assignArea(p13);
        d1.assignArea(quarantine);
        data.getDuties().add(d1);

        return data;
    }
}
