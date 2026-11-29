package com.farm.persistence;

import com.farm.model.FarmData;
import com.farm.model.Animal;
import com.farm.model.DiagnosisType;
import com.farm.model.InventoryItem;
import com.farm.model.ItemCategory;
import com.farm.model.Protocol;
import com.farm.model.Purpose;
import com.farm.model.Role;
import com.farm.model.Sex;
import com.farm.model.Species;
import com.farm.model.TreatmentPlan;
import com.farm.model.Transaction;
import com.farm.model.TransactionStatus;
import com.farm.model.TransactionType;
import com.farm.model.TxCategory;
import com.farm.model.UnitType;
import com.farm.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class JsonDataStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void invalidDataIsNotReplacedByDefaults() throws IOException {
        Path dataFile = temporaryDirectory.resolve("farm_data.json");
        String invalidJson = "{ invalid data";
        Files.writeString(dataFile, invalidJson, StandardCharsets.UTF_8);
        JsonDataStore store = new JsonDataStore(dataFile.toString());

        assertThrows(IOException.class, store::load);
        assertEquals(invalidJson, Files.readString(dataFile, StandardCharsets.UTF_8));
    }

    @Test
    void saveKeepsPreviousVersionAsBackupAndCanReloadNewData() throws IOException {
        Path dataFile = temporaryDirectory.resolve("farm_data.json");
        JsonDataStore store = new JsonDataStore(dataFile.toString());
        FarmData data = new FarmData();
        store.save(data);
        String original = Files.readString(dataFile, StandardCharsets.UTF_8);

        data.addTransaction(new Transaction(LocalDate.now(), TxCategory.MILK_SOLD, "Milk",
                TransactionType.REVENUE, 25, TransactionStatus.COMPLETED));
        store.save(data);

        assertEquals(original, Files.readString(temporaryDirectory.resolve("farm_data.json.bak"),
                StandardCharsets.UTF_8));
        assertEquals(1, store.load().getTransactions().size());
    }

    @Test
    void restoreBackupPreservesDamagedPrimaryFile() throws IOException {
        Path dataFile = temporaryDirectory.resolve("farm_data.json");
        JsonDataStore store = new JsonDataStore(dataFile.toString());
        store.save(new FarmData());
        store.save(new FarmData());
        Files.writeString(dataFile, "{ broken", StandardCharsets.UTF_8);

        assertTrue(store.hasBackup());
        store.restoreBackup();

        assertTrue(store.load().getTransactions().isEmpty());
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path ->
                    path.getFileName().toString().startsWith("farm_data.json.corrupt-")));
        }
    }

    @Test
    void reloadRebuildsSharedReferencesForScheduledTreatmentDose() throws IOException {
        Path dataFile = temporaryDirectory.resolve("farm_data.json");
        JsonDataStore store = new JsonDataStore(dataFile.toString());
        FarmData data = new FarmData();
        User veterinarian = data.createUser("Vet", "vet", "vet@example.com",
                "A-very-long-password", Role.VETERINARIAN);
        InventoryItem medication = new InventoryItem("Medicine", ItemCategory.MEDICATION, UnitType.ML, 10, 1);
        data.getInventory().add(medication);
        Animal animal = new Animal("tag-1", Species.CATTLE, "Test", Sex.FEMALE,
                LocalDate.of(2020, 1, 1), 300, 500, Purpose.MEAT, null);
        data.getAnimals().add(animal);
        Protocol protocol = new Protocol("Course", DiagnosisType.RESPIRATORY,
                medication, 2, 12, 1, false);
        data.getProtocols().add(protocol);
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 8, 0);
        data.startTreatmentPlan(animal, protocol, veterinarian, start);
        store.save(data);

        FarmData loaded = store.load();
        InventoryItem loadedMedication = loaded.getInventory().get(0);
        TreatmentPlan loadedPlan = loaded.getTreatmentPlans().get(0);
        assertSame(loadedMedication, loaded.getProtocols().get(0).getDefaultMed());
        assertSame(loaded.getAnimals().get(0), loadedPlan.getAnimal());
        assertSame(loaded.getProtocols().get(0), loadedPlan.getProtocol());
        assertSame(loadedMedication, loaded.getTasks().get(0).getRelatedItem());

        loaded.completeTask(loaded.getTasks().get(0), loaded.getUsers().get(0), start);
        assertEquals(8, loadedMedication.getInStock());
        assertEquals(8, loaded.getInventory().get(0).getInStock());
    }

    @Test
    void defaultPasswordInitializationIsPersistedAcrossLaunches() throws IOException {
        Path dataFile = temporaryDirectory.resolve("farm_data.json");
        JsonDataStore store = new JsonDataStore(dataFile.toString());
        FarmData data = new FarmData();
        data.createUser("Admin", "admin", "old-password", Role.ADMIN);
        store.save(data);

        FarmData firstLaunch = store.load();
        assertTrue(firstLaunch.initializeDefaultAccountPasswords());
        assertTrue(firstLaunch.authenticate("admin", "1234") != null);
        store.save(firstLaunch);

        firstLaunch.getUsers().get(0).setPassword("changed-password");
        store.save(firstLaunch);
        FarmData laterLaunch = store.load();
        assertFalse(laterLaunch.initializeDefaultAccountPasswords());
        assertTrue(laterLaunch.authenticate("admin", "changed-password") != null);
        assertNull(laterLaunch.authenticate("admin", "1234"));
    }
}
