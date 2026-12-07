package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Atomic, local-only profile storage for module state and keybinds. */
final class EmberProfiles {
    private final Path directory;

    EmberProfiles(Path directory) {
        this.directory = directory;
    }

    void save(String name) throws IOException {
        Path target = profilePath(name);
        Files.createDirectories(directory);
        Properties properties = new Properties();
        for (EmberFeatures.Feature feature : EmberFeatures.all()) {
            String prefix = feature.id + ".";
            properties.setProperty(prefix + "enabled", Boolean.toString(feature.toggled));
            properties.setProperty(prefix + "mode", feature.mode.name());
            properties.setProperty(prefix + "key", EmberFeatures.keyName(feature));
        }

        Path temporary = Files.createTempFile(directory, "profile-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, "EMBER profile: " + name);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    void load(String name) throws IOException {
        Path path = profilePath(name);
        if (!Files.isRegularFile(path)) throw new IOException("Profile does not exist: " + name);
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
        }
        for (EmberFeatures.Feature feature : EmberFeatures.all()) {
            String prefix = feature.id + ".";
            String enabled = properties.getProperty(prefix + "enabled");
            String mode = properties.getProperty(prefix + "mode");
            String key = properties.getProperty(prefix + "key");
            if (enabled != null) feature.toggled = Boolean.parseBoolean(enabled);
            if (mode != null) {
                try { feature.mode = EmberFeatures.Mode.valueOf(mode.toUpperCase()); }
                catch (IllegalArgumentException ignored) { /* Ignore invalid profile values. */ }
            }
            if (key != null) {
                int parsed = EmberFeatures.parseKey(key);
                if (parsed != org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) feature.key = parsed;
            }
        }
    }

    String list() throws IOException {
        if (!Files.isDirectory(directory)) return "";
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(file -> file.endsWith(".properties"))
                    .map(file -> file.substring(0, file.length() - ".properties".length()))
                    .sorted()
                    .collect(java.util.stream.Collectors.joining(", "));
        }
    }

    private Path profilePath(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException("Profile names must be 1-32 letters, numbers, _ or -");
        }
        Path path = directory.resolve(name + ".properties").normalize();
        if (!path.getParent().equals(directory.normalize())) {
            throw new IllegalArgumentException("Invalid profile name");
        }
        return path;
    }
}
