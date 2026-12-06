package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Separate file from the HUD config so the two never overwrite each other. */
final class ModulesConfig {

    static void load(Path path) {
        if (!Files.isRegularFile(path)) return;
        try {
            EmberModules.REGISTRY.loadYaml(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException failure) {
            System.err.println("EMBER could not read module config: " + failure.getMessage());
        }
    }

    static void save(Path path) {
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "ember-modules-", ".tmp");
            Files.writeString(temporary, EmberModules.REGISTRY.toYaml(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            System.err.println("EMBER could not write module config: " + failure.getMessage());
        } finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }
}
