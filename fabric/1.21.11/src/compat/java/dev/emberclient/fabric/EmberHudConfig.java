package dev.emberclient.fabric;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Local-only persistent preferences for the compatibility HUD.
 *
 * Writes are atomic so an interrupted game shutdown cannot leave a half-written
 * settings file. Unknown keys are ignored, allowing newer versions to extend
 * the file without breaking older adapters.
 */
final class EmberHudConfig {
    private static final String FILE_NAME = "hud.properties";

    private EmberHudConfig() { }

    record State(boolean fps, boolean coordinates, boolean keystrokes, boolean focus) {
        static State defaults() {
            return new State(true, true, false, false);
        }
    }

    static State load(Path gameDirectory) {
        Path path = path(gameDirectory);
        if (!Files.isRegularFile(path)) {
            return State.defaults();
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            State defaults = State.defaults();
            return new State(
                    parse(properties, "fps", defaults.fps()),
                    parse(properties, "coordinates", defaults.coordinates()),
                    parse(properties, "keystrokes", defaults.keystrokes()),
                    parse(properties, "focus", defaults.focus())
            );
        } catch (IOException | IllegalArgumentException failure) {
            System.err.println("EMBER could not read HUD settings: " + failure.getMessage());
            return State.defaults();
        }
    }

    static void save(Path gameDirectory, State state) {
        Path path = path(gameDirectory);
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "ember-hud-", ".tmp");

            Properties properties = new Properties();
            properties.setProperty("fps", Boolean.toString(state.fps()));
            properties.setProperty("coordinates", Boolean.toString(state.coordinates()));
            properties.setProperty("keystrokes", Boolean.toString(state.keystrokes()));
            properties.setProperty("focus", Boolean.toString(state.focus()));

            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "EMBER HUD preferences - local only");
            }

            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            System.err.println("EMBER could not save HUD settings: " + failure.getMessage());
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // The target file has already been saved; temporary cleanup is best-effort.
                }
            }
        }
    }

    private static boolean parse(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        return fallback;
    }

    private static Path path(Path gameDirectory) {
        return gameDirectory.resolve("config").resolve("ember").resolve(FILE_NAME);
    }
}
