package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Persistent screen-space positions for draggable client HUD elements. */
final class EmberHudLayout {
    record Position(int x, int y) { }
    private static final Map<String, Position> POSITIONS = new HashMap<>();

    private EmberHudLayout() { }

    static Position get(String id, int defaultX, int defaultY) {
        return POSITIONS.getOrDefault(id, new Position(defaultX, defaultY));
    }

    static void set(String id, int x, int y) {
        POSITIONS.put(id, new Position(Math.max(0, x), Math.max(0, y)));
    }

    static Path path() {
        return MinecraftConfig.path().getParent().resolve("hud.properties");
    }

    static void load() {
        Path path = path();
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
            for (String id : new String[]{"fps", "cps", "effects", "coords", "ping", "clock", "focus", "sprint", "armor", "session", "keystrokes", "bedwars", "inventory", "direction", "dimension", "memory"}) {
                String x = properties.getProperty(id + ".x");
                String y = properties.getProperty(id + ".y");
                if (x == null || y == null) continue;
                try { set(id, Integer.parseInt(x), Integer.parseInt(y)); }
                catch (NumberFormatException ignored) { /* Keep default position. */ }
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not load HUD layout: " + exception.getMessage());
        }
    }

    static void save() {
        Path path = path();
        Properties properties = new Properties();
        for (Map.Entry<String, Position> entry : POSITIONS.entrySet()) {
            properties.setProperty(entry.getKey() + ".x", Integer.toString(entry.getValue().x()));
            properties.setProperty(entry.getKey() + ".y", Integer.toString(entry.getValue().y()));
        }
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "ember-hud-", ".tmp");
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, "EMBER HUD layout");
            }
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not save HUD layout: " + exception.getMessage());
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (IOException ignored) { /* Best-effort cleanup. */ }
            }
        }
    }

    static void reset() {
        POSITIONS.clear();
        save();
    }
}
