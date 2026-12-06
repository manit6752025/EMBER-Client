package dev.emberclient.fabric;

import java.util.LinkedHashMap;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only feature registry. Toggle features latch their state; hold
 * features are active only while their configured key is down.
 */
final class EmberFeatures {
    enum Mode { TOGGLE, HOLD }

    static final class Feature {
        final String id;
        final String name;
        final String description;
        final int key;
        final Mode mode;
        boolean toggled;

        Feature(String id, String name, String description, int key, Mode mode) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.key = key;
            this.mode = mode;
        }

        boolean active(long window) {
            if (mode == Mode.HOLD) {
                return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
            }
            return toggled;
        }
    }

    private static final Map<String, Feature> FEATURES = new LinkedHashMap<>();

    static {
        register(new Feature("fps", "FPS Counter", "Live frame-rate display", GLFW.GLFW_KEY_F6, Mode.TOGGLE));
        register(new Feature("coords", "Coordinates", "Player block position", GLFW.GLFW_KEY_F7, Mode.TOGGLE));
        register(new Feature("keystrokes", "Keystrokes", "WASD and mouse-button display", GLFW.GLFW_KEY_F8, Mode.TOGGLE));
        register(new Feature("focus", "Focus Indicator", "Visible only while Left Alt is held", GLFW.GLFW_KEY_LEFT_ALT, Mode.HOLD));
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

    static void toggle(String id) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) {
            feature.toggled = !feature.toggled;
        }
    }

    static void set(String id, boolean enabled) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) {
            feature.toggled = enabled;
        }
    }

    static String keyName(Feature feature) {
        return switch (feature.key) {
            case GLFW.GLFW_KEY_F6 -> "F6";
            case GLFW.GLFW_KEY_F7 -> "F7";
            case GLFW.GLFW_KEY_F8 -> "F8";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            default -> "UNBOUND";
        };
    }
}
