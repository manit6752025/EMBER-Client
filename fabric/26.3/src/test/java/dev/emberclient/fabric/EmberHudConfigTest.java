package dev.emberclient.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class EmberHudConfigTest {
    @TempDir
    Path gameDirectory;

    @Test
    void missingFileUsesSafeDefaults() {
        assertEquals(new EmberHudConfig.State(true, true, false, false),
                EmberHudConfig.load(gameDirectory));
    }

    @Test
    void savedPreferencesRoundTrip() {
        EmberHudConfig.State expected = new EmberHudConfig.State(false, true, true, true);

        EmberHudConfig.save(gameDirectory, expected);

        assertEquals(expected, EmberHudConfig.load(gameDirectory));
        assertTrue(Files.isRegularFile(settingsFile()));
    }

    @Test
    void malformedAndMissingValuesFallBackIndependently() throws IOException {
        Files.createDirectories(settingsFile().getParent());
        Files.writeString(settingsFile(),
                "fps=not-a-boolean\ncoordinates=false\nunknown=true\n");

        EmberHudConfig.State actual = EmberHudConfig.load(gameDirectory);

        assertTrue(actual.fps());
        assertFalse(actual.coordinates());
        assertFalse(actual.keystrokes());
        assertFalse(actual.focus());
    }

    @Test
    void repeatedSavesLeaveOnlyTheFinalSettingsFile() throws IOException {
        EmberHudConfig.save(gameDirectory, new EmberHudConfig.State(false, false, true, false));
        EmberHudConfig.State expected = new EmberHudConfig.State(true, false, true, true);
        EmberHudConfig.save(gameDirectory, expected);

        assertEquals(expected, EmberHudConfig.load(gameDirectory));

        try (Stream<Path> files = Files.list(settingsFile().getParent())) {
            assertEquals(1L, files.count(), "temporary settings files should be cleaned up");
        }
    }

    private Path settingsFile() {
        return gameDirectory.resolve("config").resolve("ember").resolve("hud.properties");
    }
}
