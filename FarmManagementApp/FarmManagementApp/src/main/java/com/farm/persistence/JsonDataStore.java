package com.farm.persistence;

import com.farm.model.*;
import com.google.gson.*;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class JsonDataStore implements DataStore {
    private final Path file;
    private final Gson gson;

    public JsonDataStore(String filePath) {
        this.file = Path.of(filePath).toAbsolutePath().normalize();
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .registerTypeAdapter(User.class, new UserPolymorphicAdapter())
                .create();
    }

    @Override
    public FarmData load() throws IOException {
        if (Files.notExists(file)) {
            if (Files.exists(backupPath())) {
                throw new IOException("Farm data is missing; a backup is available at " + backupPath());
            }
            return SeedDataFactory.createDefaultFarmData();
        }
        return read(file);
    }

    public boolean hasBackup() {
        return Files.isRegularFile(backupPath());
    }

    public void restoreBackup() throws IOException {
        Path backup = backupPath();
        if (!Files.isRegularFile(backup)) {
            throw new IOException("No farm data backup is available.");
        }
        read(backup);

        Path parent = file.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tempFile = createTempFile();
        try {
            Files.copy(backup, tempFile, StandardCopyOption.REPLACE_EXISTING);
            if (Files.exists(file)) {
                String timestamp = LocalDateTime.now().toString().replace(':', '-');
                Path damagedFile = file.resolveSibling(file.getFileName() + ".corrupt-" + timestamp);
                Files.move(file, damagedFile, StandardCopyOption.REPLACE_EXISTING);
            }
            moveIntoPlace(tempFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private FarmData read(Path source) throws IOException {
        try (Reader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
            FarmData data = gson.fromJson(reader, FarmData.class);
            if (data == null) {
                throw new IOException("Farm data file is empty: " + source);
            }
            data.rebuildReferences();
            return data;
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException | NullPointerException e) {
            throw new IOException("Farm data file is invalid and was not replaced: " + source, e);
        }
    }

    @Override
    public void save(FarmData data) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path tempFile = createTempFile();
        try {
                try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8,
                        StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                gson.toJson(data, writer);
            }

            try (FileChannel channel = FileChannel.open(tempFile, StandardOpenOption.WRITE)) {
                channel.force(true);
            }

            if (Files.exists(file)) Files.copy(file, backupPath(), StandardCopyOption.REPLACE_EXISTING);
            moveIntoPlace(tempFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private Path createTempFile() throws IOException {
        Path parent = file.getParent();
        String prefix = file.getFileName().toString();
        if (prefix.length() < 3) prefix = (prefix + "___").substring(0, 3);
        return Files.createTempFile(parent, prefix, ".tmp");
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private void moveIntoPlace(Path tempFile) throws IOException {
        try {
            Files.move(tempFile, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static class LocalDateAdapter implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDate deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            return LocalDate.parse(json.getAsString());
        }
    }

    private static class LocalDateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        @Override
        public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            return LocalDateTime.parse(json.getAsString());
        }
    }

    private static class UserPolymorphicAdapter implements JsonSerializer<User>, JsonDeserializer<User> {
        @Override
        public JsonElement serialize(User src, Type typeOfSrc, JsonSerializationContext context) {
            return context.serialize(src, src.getClass());
        }

        @Override
        public User deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();
            String roleStr = obj.get("role").getAsString();
            Role role = Role.valueOf(roleStr);
            return switch (role) {
                case ADMIN -> context.deserialize(json, Admin.class);
                case VETERINARIAN -> context.deserialize(json, Veterinarian.class);
                case CATTLE_HANDLER -> context.deserialize(json, CattleHandler.class);
                case COOP_WORKER -> context.deserialize(json, CoopWorker.class);
            };
        }
    }
}
