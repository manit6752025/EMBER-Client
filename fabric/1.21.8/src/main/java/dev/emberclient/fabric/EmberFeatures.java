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

    static {
        register(new Feature("fps", "FPS Counter", "Live frame-rate display", "HUD", GLFW.GLFW_KEY_F6, Mode.TOGGLE));
        register(new Feature("coords", "Coordinates", "Player block position", "HUD", GLFW.GLFW_KEY_F7, Mode.TOGGLE));
        register(new Feature("keystrokes", "Keystrokes", "WASD and mouse-button display", "HUD", GLFW.GLFW_KEY_F8, Mode.TOGGLE));
        register(new Feature("focus", "Focus Indicator", "Visible only while Left Alt is held", "ACCESSIBILITY", GLFW.GLFW_KEY_LEFT_ALT, Mode.HOLD));
        register(new Feature("ping", "Ping", "Current connection latency", "INFO", GLFW.GLFW_KEY_F9, Mode.TOGGLE));
        register(new Feature("clock", "World Clock", "Local clock overlay", "INFO", GLFW.GLFW_KEY_F10, Mode.TOGGLE));
        register(new Feature("sprint", "Sprint Status", "Shows when sprinting", "HUD", GLFW.GLFW_KEY_F11, Mode.TOGGLE));
        register(new Feature("armor", "Armor Status", "Armor durability overview", "HUD", GLFW.GLFW_KEY_F12, Mode.TOGGLE));
        register(new Feature("bedwars", "BedWars HUD", "Visible match timer, resources and bed state", "MINIGAME", GLFW.GLFW_KEY_UNKNOWN, Mode.TOGGLE));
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
        for (Feature feature : FEATURES.values()) {
            if (feature.mode != Mode.TOGGLE || feature.key == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = GLFW.glfwGetKey(window, feature.key) == GLFW.GLFW_PRESS;
            boolean wasDown = KEY_STATES.getOrDefault(feature.key, false);
            if (down && !wasDown) feature.toggled = !feature.toggled;
            KEY_STATES.put(feature.key, down);
        }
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
        String key = name.toUpperCase().replace('-', '_');
        return switch (key) {
            case "SPACE" -> GLFW.GLFW_KEY_SPACE;
            case "LALT", "LEFT_ALT" -> GLFW.GLFW_KEY_LEFT_ALT;
            case "RALT", "RIGHT_ALT" -> GLFW.GLFW_KEY_RIGHT_ALT;
            case "LSHIFT", "LEFT_SHIFT" -> GLFW.GLFW_KEY_LEFT_SHIFT;
            case "RSHIFT", "RIGHT_SHIFT" -> GLFW.GLFW_KEY_RIGHT_SHIFT;
            case "LCTRL", "LEFT_CTRL" -> GLFW.GLFW_KEY_LEFT_CONTROL;
            case "RCTRL", "RIGHT_CTRL" -> GLFW.GLFW_KEY_RIGHT_CONTROL;
            case "W" -> GLFW.GLFW_KEY_W;
            case "A" -> GLFW.GLFW_KEY_A;
            case "S" -> GLFW.GLFW_KEY_S;
            case "D" -> GLFW.GLFW_KEY_D;
            default -> {
                if (key.matches("F([1-9]|1[0-2])")) {
                    yield GLFW.GLFW_KEY_F1 + Integer.parseInt(key.substring(1)) - 1;
                }
                yield GLFW.GLFW_KEY_UNKNOWN;
            }
        };
    }

    static String keyName(Feature feature) {
        int key = feature.key;
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R-ALT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L-SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R-SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L-CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R-CTRL";
            case GLFW.GLFW_KEY_W -> "W";
            case GLFW.GLFW_KEY_A -> "A";
            case GLFW.GLFW_KEY_S -> "S";
            case GLFW.GLFW_KEY_D -> "D";
            default -> "UNBOUND";
        };
    }

    static void load(Path path) {
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
            for (Feature feature : FEATURES.values()) {
                String key = properties.getProperty(feature.id + ".key");
                String mode = properties.getProperty(feature.id + ".mode");
                String enabled = properties.getProperty(feature.id + ".enabled");
                if (key != null) {
                    int parsed = parseKey(key);
                    if (parsed != GLFW.GLFW_KEY_UNKNOWN) feature.key = parsed;
                }
                if (mode != null) {
                    try { feature.mode = Mode.valueOf(mode.toUpperCase()); }
                    catch (IllegalArgumentException ignored) { /* Keep safe default. */ }
                }
                if (enabled != null) feature.toggled = Boolean.parseBoolean(enabled);
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not load keybinds: " + exception.getMessage());
        }
    }

    static void save(Path path) {
        Properties properties = new Properties();
        for (Feature feature : FEATURES.values()) {
            properties.setProperty(feature.id + ".key", keyName(feature));
            properties.setProperty(feature.id + ".mode", feature.mode.name().toLowerCase());
            properties.setProperty(feature.id + ".enabled", Boolean.toString(feature.toggled));
        }
        try {
            Files.createDirectories(path.getParent());
            try (var output = Files.newOutputStream(path)) {
                properties.store(output, "EMBER client feature configuration");
            }
        } catch (IOException exception) {
            System.err.println("EMBER could not save keybinds: " + exception.getMessage());
        }
    }
}
