package dev.voidclient.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.voidclient.setting.Setting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.function.Consumer;

public final class ConfigManager {
    private final Path file;
    private final List<? extends Configurable> entries;
    private final Consumer<String> warn;
    private boolean dirty;

    public ConfigManager(Path file, List<? extends Configurable> entries, Consumer<String> warn) {
        this.file = file;
        this.entries = entries;
        this.warn = warn;
    }

    public void markDirty() {
        dirty = true;
    }

    public void saveIfDirty() {
        if (dirty) save();
    }

    public void load() {
        if (!Files.exists(file)) return;
        JsonObject modules;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            modules = root.getAsJsonObject("modules");
            if (modules == null) throw new IllegalStateException("no \"modules\" object");
        } catch (IOException | RuntimeException e) {
            warn.accept("Config unreadable, using defaults: " + e.getMessage());
            quarantine();
            return;
        }
        for (Configurable entry : entries) {
            JsonElement element = modules.get(entry.id());
            if (element == null || !element.isJsonObject()) continue;
            try {
                apply(entry, element.getAsJsonObject());
            } catch (RuntimeException e) {
                warn.accept("Bad config for " + entry.id() + ": " + e.getMessage());
            }
        }
        dirty = false;
    }

    private void apply(Configurable entry, JsonObject object) {
        JsonElement settings = object.get("settings");
        if (settings != null && settings.isJsonObject()) {
            for (Setting<?> setting : entry.settings()) {
                JsonElement value = settings.getAsJsonObject().get(setting.name());
                if (value != null) setting.fromJson(value);
            }
        }
        JsonElement key = object.get("key");
        if (key != null && key.isJsonPrimitive() && key.getAsJsonPrimitive().isNumber()) {
            int code = key.getAsInt();
            entry.setKey(code >= KeyRules.FIRST_KEY && code <= KeyRules.LAST_KEY ? code : KeyRules.NONE);
        }
        JsonElement enabled = object.get("enabled");
        if (entry.toggleable() && enabled != null && enabled.isJsonPrimitive()
                && enabled.getAsJsonPrimitive().isBoolean()) {
            entry.setEnabled(enabled.getAsBoolean());
        }
    }

    private void quarantine() {
        try {
            Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
            Files.move(file, backup);
            warn.accept("Old config kept as " + backup.getFileName());
        } catch (IOException e) {
            warn.accept("Could not move the bad config: " + e.getMessage());
        }
    }

    public void save() {
        JsonObject modules = new JsonObject();
        for (Configurable entry : entries) {
            JsonObject object = new JsonObject();
            if (entry.toggleable()) object.add("enabled", new JsonPrimitive(entry.isEnabled()));
            object.add("key", new JsonPrimitive(entry.key()));
            JsonObject settings = new JsonObject();
            for (Setting<?> setting : entry.settings()) settings.add(setting.name(), setting.toJson());
            object.add("settings", settings);
            modules.add(entry.id(), object);
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("modules", modules);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException e) {
            warn.accept("Config save failed: " + e.getMessage());
        }
    }
}
