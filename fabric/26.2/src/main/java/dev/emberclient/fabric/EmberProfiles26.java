package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Local YAML settings profiles for the 26.x adapter. */
final class EmberProfiles26 {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private final Path directory;
    private final Path config;

    EmberProfiles26(Path gameDirectory) {
        this.config = gameDirectory.resolve("config/ember/client.yml");
        this.directory = gameDirectory.resolve("config/ember/profiles");
    }

    void save(String name) throws IOException {
        Path target = profilePath(name);
        EmberFeatures26.saveNow();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "profile-", ".tmp");
        try {
            Files.copy(config, temporary, StandardCopyOption.REPLACE_EXISTING);
            moveAtomically(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    void load(String name) throws IOException {
        Path source = profilePath(name);
        if (!Files.isRegularFile(source)) throw new IOException("Profile does not exist: " + name);
        Files.createDirectories(config.getParent());
        Path temporary = Files.createTempFile(config.getParent(), "ember-profile-", ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            moveAtomically(temporary, config);
        } finally {
            Files.deleteIfExists(temporary);
        }
        EmberFeatures26.load(config);
    }

    List<String> list() throws IOException {
        if (!Files.isDirectory(directory)) return List.of();
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".yml"))
                    .map(name -> name.substring(0, name.length() - 4))
                    .sorted()
                    .toList();
        }
    }

    private Path profilePath(String name) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Profile names must use 1-32 letters, digits, '_' or '-'.");
        }
        return directory.resolve(name + ".yml").normalize();
    }

    private static void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
