package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import org.lwjgl.glfw.GLFW;

/** Client-only feature registry with configurable toggle and hold keybinds. */
final class EmberFeatures {
    enum Mode { TOGGLE, HOLD }

    static final class Feature {
        final String id;
        final String name;
        final String description;
        final String category;
        int key;
        Mode mode;
        boolean toggled;

        Feature(String id, String name, String description, String category, int key, Mode mode) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.category = category;
            this.key = key;
            this.mode = mode;
        }

        boolean active(long window) {
            return mode == Mode.HOLD
                    ? GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS
                    : toggled;
        }
    }

    private static final Map<String, Feature> FEATURES = new LinkedHashMap<>();
    private static final Map<Integer, Boolean> KEY_STATES = new LinkedHashMap<>();
    private static Path activeConfigPath;

    static {
        register(new Feature("fps", "FPS Counter", "Live frame-rate display", "HUD", GLFW.GLFW_KEY_F6, Mode.TOGGLE));
        register(new Feature("effects", "Effect Tracker", "Active potion effects and remaining duration", "HUD", GLFW.GLFW_KEY_P, Mode.TOGGLE));
        register(new Feature("cps", "Click Speed", "Local left and right clicks per second", "INFO", GLFW.GLFW_KEY_O, Mode.TOGGLE));
        register(new Feature("coords", "Coordinates", "Player block position", "HUD", GLFW.GLFW_KEY_F7, Mode.TOGGLE));
        register(new Feature("keystrokes", "Keystrokes", "WASD and mouse-button display", "HUD", GLFW.GLFW_KEY_F8, Mode.TOGGLE));
        register(new Feature("focus", "Focus Indicator", "Visible only while Left Alt is held", "ACCESSIBILITY", GLFW.GLFW_KEY_LEFT_ALT, Mode.HOLD));
        register(new Feature("ping", "Ping", "Current connection latency", "INFO", GLFW.GLFW_KEY_F9, Mode.TOGGLE));
        register(new Feature("clock", "World Clock", "Local clock overlay", "INFO", GLFW.GLFW_KEY_F10, Mode.TOGGLE));
        register(new Feature("sprint", "Sprint Status", "Shows when sprinting", "HUD", GLFW.GLFW_KEY_F11, Mode.TOGGLE));
        register(new Feature("armor", "Armor Status", "Armor durability overview", "HUD", GLFW.GLFW_KEY_F12, Mode.TOGGLE));
        register(new Feature("inventory", "Inventory Overview", "Live hotbar item and stack-count overview", "HUD", GLFW.GLFW_KEY_F4, Mode.TOGGLE));
        register(new Feature("direction", "Direction HUD", "Cardinal heading and yaw", "HUD", GLFW.GLFW_KEY_F5, Mode.TOGGLE));
        register(new Feature("dimension", "Dimension HUD", "Current world dimension identifier", "INFO", GLFW.GLFW_KEY_UNKNOWN, Mode.TOGGLE));
        register(new Feature("bedwars", "BedWars HUD", "Visible match timer, resources and bed state", "MINIGAME", GLFW.GLFW_KEY_UNKNOWN, Mode.TOGGLE));
        register(new Feature("session", "Session Stats", "Session duration and local deaths", "INFO", GLFW.GLFW_KEY_UNKNOWN, Mode.TOGGLE));
        register(new Feature("memory", "Memory Monitor", "Java heap usage and allocation headroom", "INFO", GLFW.GLFW_KEY_UNKNOWN, Mode.TOGGLE));
    }

    private EmberFeatures() { }

    private static void register(Feature feature) {
        FEATURES.put(feature.id, feature);
    }

    static Feature get(String id) {
        return FEATURES.get(id.toLowerCase());
    }

    static Iterable<Feature> all() {
        return FEATURES.values();
    }

    static boolean enabled(String id, long window) {
        Feature feature = get(id);
        return feature != null && feature.active(window);
    }

    static void tick(long window) {
        boolean changed = false;
        for (Feature feature : FEATURES.values()) {
            if (feature.mode != Mode.TOGGLE || feature.key == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = GLFW.glfwGetKey(window, feature.key) == GLFW.GLFW_PRESS;
            boolean wasDown = KEY_STATES.getOrDefault(feature.key, false);
            if (down && !wasDown) { feature.toggled = !feature.toggled; changed = true; }
            KEY_STATES.put(feature.key, down);
        }
        if (changed && activeConfigPath != null) save(activeConfigPath);
    }

    static Feature keyConflict(int key, String exceptId) {
        for (Feature feature : FEATURES.values()) {
            if (!feature.id.equals(exceptId) && feature.key == key) return feature;
        }
        return null;
    }

    static void toggle(String id) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) feature.toggled = !feature.toggled;
    }

    static void set(String id, boolean enabled) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) feature.toggled = enabled;
    }

    static int parseKey(String name) {
        String key = name.toUpperCase(java.util.Locale.ROOT).replace('-', '_');
        if (key.length() == 1) {
            char value = key.charAt(0);
            if (value >= 'A' && value <= 'Z') return GLFW.GLFW_KEY_A + value - 'A';
            if (value >= '0' && value <= '9') return GLFW.GLFW_KEY_0 + value - '0';
        }
        if (key.matches("F([1-9]|1[0-2])")) {
            return GLFW.GLFW_KEY_F1 + Integer.parseInt(key.substring(1)) - 1;
        }
        return switch (key) {
            case "SPACE" -> GLFW.GLFW_KEY_SPACE;
            case "TAB" -> GLFW.GLFW_KEY_TAB;
            case "ENTER", "RETURN" -> GLFW.GLFW_KEY_ENTER;
            case "ESC", "ESCAPE" -> GLFW.GLFW_KEY_ESCAPE;
            case "BACKSPACE" -> GLFW.GLFW_KEY_BACKSPACE;
            case "DELETE", "DEL" -> GLFW.GLFW_KEY_DELETE;
            case "INSERT", "INS" -> GLFW.GLFW_KEY_INSERT;
            case "HOME" -> GLFW.GLFW_KEY_HOME;
            case "END" -> GLFW.GLFW_KEY_END;
            case "PAGE_UP", "PGUP" -> GLFW.GLFW_KEY_PAGE_UP;
            case "PAGE_DOWN", "PGDN" -> GLFW.GLFW_KEY_PAGE_DOWN;
            case "UP" -> GLFW.GLFW_KEY_UP;
            case "DOWN" -> GLFW.GLFW_KEY_DOWN;
            case "LEFT" -> GLFW.GLFW_KEY_LEFT;
            case "RIGHT" -> GLFW.GLFW_KEY_RIGHT;
            case "CAPS_LOCK" -> GLFW.GLFW_KEY_CAPS_LOCK;
            case "LALT", "LEFT_ALT" -> GLFW.GLFW_KEY_LEFT_ALT;
            case "RALT", "RIGHT_ALT" -> GLFW.GLFW_KEY_RIGHT_ALT;
            case "LSHIFT", "LEFT_SHIFT" -> GLFW.GLFW_KEY_LEFT_SHIFT;
            case "RSHIFT", "RIGHT_SHIFT" -> GLFW.GLFW_KEY_RIGHT_SHIFT;
            case "LCTRL", "LEFT_CTRL" -> GLFW.GLFW_KEY_LEFT_CONTROL;
            case "RCTRL", "RIGHT_CTRL" -> GLFW.GLFW_KEY_RIGHT_CONTROL;
            case "L SUPER", "LSUPER", "LEFT_SUPER" -> GLFW.GLFW_KEY_LEFT_SUPER;
            case "RSUPER", "RIGHT_SUPER" -> GLFW.GLFW_KEY_RIGHT_SUPER;
            case "MINUS" -> GLFW.GLFW_KEY_MINUS;
            case "EQUAL" -> GLFW.GLFW_KEY_EQUAL;
            case "LEFT_BRACKET" -> GLFW.GLFW_KEY_LEFT_BRACKET;
            case "RIGHT_BRACKET" -> GLFW.GLFW_KEY_RIGHT_BRACKET;
            case "BACKSLASH" -> GLFW.GLFW_KEY_BACKSLASH;
            case "SEMICOLON" -> GLFW.GLFW_KEY_SEMICOLON;
            case "APOSTROPHE" -> GLFW.GLFW_KEY_APOSTROPHE;
            case "GRAVE" -> GLFW.GLFW_KEY_GRAVE_ACCENT;
            case "COMMA" -> GLFW.GLFW_KEY_COMMA;
            case "PERIOD" -> GLFW.GLFW_KEY_PERIOD;
            case "SLASH" -> GLFW.GLFW_KEY_SLASH;
            default -> GLFW.GLFW_KEY_UNKNOWN;
        };
    }

    static String keyName(Feature feature) {
        return keyName(feature.key);
    }

    static String keyName(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return String.valueOf((char) ('A' + key - GLFW.GLFW_KEY_A));
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return String.valueOf((char) ('0' + key - GLFW.GLFW_KEY_0));
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_ESCAPE -> "ESCAPE";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACKSPACE";
            case GLFW.GLFW_KEY_DELETE -> "DELETE";
            case GLFW.GLFW_KEY_INSERT -> "INSERT";
            case GLFW.GLFW_KEY_HOME -> "HOME";
            case GLFW.GLFW_KEY_END -> "END";
            case GLFW.GLFW_KEY_PAGE_UP -> "PAGE_UP";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PAGE_DOWN";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS_LOCK";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_SUPER -> "LSUPER";
            case GLFW.GLFW_KEY_RIGHT_SUPER -> "RSUPER";
            case GLFW.GLFW_KEY_MINUS -> "MINUS";
            case GLFW.GLFW_KEY_EQUAL -> "EQUAL";
            case GLFW.GLFW_KEY_LEFT_BRACKET -> "LEFT_BRACKET";
            case GLFW.GLFW_KEY_RIGHT_BRACKET -> "RIGHT_BRACKET";
            case GLFW.GLFW_KEY_BACKSLASH -> "BACKSLASH";
            case GLFW.GLFW_KEY_SEMICOLON -> "SEMICOLON";
            case GLFW.GLFW_KEY_APOSTROPHE -> "APOSTROPHE";
            case GLFW.GLFW_KEY_GRAVE_ACCENT -> "GRAVE";
            case GLFW.GLFW_KEY_COMMA -> "COMMA";
            case GLFW.GLFW_KEY_PERIOD -> "PERIOD";
            case GLFW.GLFW_KEY_SLASH -> "SLASH";
            default -> "UNBOUND";
        };
    }

    static boolean supportedKey(int key) {
        return !keyName(key).equals("UNBOUND");
    }

    static void load(Path path) {
        activeConfigPath = path;
        if (Files.isRegularFile(path)) {
            loadYaml(path);
            return;
        }
        // One-time backwards-compatible import from the previous Properties format.
        Path legacy = path.resolveSibling("keybinds.properties");
        if (Files.isRegularFile(legacy)) {
            loadLegacyProperties(legacy);
            save(path);
        }
    }

    private static void loadYaml(Path path) {
        try {
            int schema = 0;
            String currentFeature = null;
            Map<String, Map<String, String>> values = new LinkedHashMap<>();
            for (String raw : Files.readAllLines(path, java.nio.charset.StandardCharsets.UTF_8)) {
                if (raw.isBlank() || raw.stripLeading().startsWith("#")) continue;
                if (!raw.startsWith(" ") && raw.startsWith("version:")) {
                    schema = Integer.parseInt(raw.substring("version:".length()).trim());
                } else if (raw.startsWith("  ") && !raw.startsWith("    ") && raw.trim().endsWith(":")) {
                    currentFeature = raw.trim().substring(0, raw.trim().length() - 1);
                    values.put(currentFeature, new LinkedHashMap<>());
                } else if (raw.startsWith("    ") && currentFeature != null) {
                    int separator = raw.indexOf(':', 4);
                    if (separator > 4) {
                        String key = raw.substring(4, separator).trim();
                        String value = raw.substring(separator + 1).trim();
                        values.get(currentFeature).put(key, unquote(value));
                    }
                }
            }
            if (schema != 1) {
                System.err.println("EMBER YAML config has an unsupported schema version; keeping defaults.");
                return;
            }
            for (Feature feature : FEATURES.values()) {
                Map<String, String> settings = values.get(feature.id);
                if (settings == null) continue;
                String key = settings.get("key");
                String mode = settings.get("mode");
                String enabled = settings.get("enabled");
                if (key != null) {
                    int parsed = parseKey(key);
                    if (parsed != GLFW.GLFW_KEY_UNKNOWN) feature.key = parsed;
                }
                if (mode != null) {
                    try { feature.mode = Mode.valueOf(mode.toUpperCase(java.util.Locale.ROOT)); }
                    catch (IllegalArgumentException ignored) { /* Keep safe default. */ }
                }
                if (enabled != null && (enabled.equals("true") || enabled.equals("false"))) {
                    feature.toggled = Boolean.parseBoolean(enabled);
                }
            }
        } catch (IOException | NumberFormatException exception) {
            System.err.println("EMBER could not load YAML config: " + exception.getMessage());
        }
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static void loadLegacyProperties(Path path) {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
            int schema;
            try { schema = Integer.parseInt(properties.getProperty("config.version", "0")); }
            catch (NumberFormatException exception) { schema = 0; }
            if (schema > 1) {
                System.err.println("EMBER legacy config is newer than this client; keeping defaults.");
                return;
            }
            for (Feature feature : FEATURES.values()) {
                String key = properties.getProperty(feature.id + ".key");
                String mode = properties.getProperty(feature.id + ".mode");
                String enabled = properties.getProperty(feature.id + ".enabled");
                if (key != null) {
                    int parsed = parseKey(key);
                    if (parsed != GLFW.GLFW_KEY_UNKNOWN) feature.key = parsed;
                }
                if (mode != null) {
                    try { feature.mode = Mode.valueOf(mode.toUpperCase(java.util.Locale.ROOT)); }
                    catch (IllegalArgumentException ignored) { /* Keep safe default. */ }
                }
                if (enabled != null) feature.toggled = Boolean.parseBoolean(enabled);
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not import legacy config: " + exception.getMessage());
        }
    }

    static void save(Path path) {
        StringBuilder yaml = new StringBuilder("# EMBER client settings. Edit values carefully; unknown keys are ignored.\n");
        yaml.append("version: 1\nfeatures:\n");
        for (Feature feature : FEATURES.values()) {
            yaml.append("  ").append(feature.id).append(":\n")
                    .append("    key: ").append(keyName(feature)).append("\n")
                    .append("    mode: ").append(feature.mode.name().toLowerCase(java.util.Locale.ROOT)).append("\n")
                    .append("    enabled: ").append(feature.toggled).append("\n");
        }
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "ember-config-", ".tmp");
            Files.writeString(temporary, yaml, java.nio.charset.StandardCharsets.UTF_8);
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not save YAML config: " + exception.getMessage());
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (IOException ignored) { /* Best-effort cleanup. */ }
            }
        }
    }
}
