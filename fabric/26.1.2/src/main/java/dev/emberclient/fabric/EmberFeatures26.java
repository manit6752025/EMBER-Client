package dev.emberclient.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;

/** Small 26.x feature registry with native key mappings and hold/toggle state. */
final class EmberFeatures26 {
    enum Mode { TOGGLE, HOLD }

    static final class Feature {
        final String id;
        final String name;
        final KeyMapping key;
        Mode mode;
        boolean toggled;

        Feature(String id, String name, KeyMapping key, Mode mode, boolean toggled) {
            this.id = id;
            this.name = name;
            this.key = key;
            this.mode = mode;
            this.toggled = toggled;
        }

        boolean active() { return mode == Mode.HOLD ? key.isDown() : toggled; }
    }

    private static final List<Feature> FEATURES = new ArrayList<>();
    private static InputConstants.Type inputType;
    private EmberFeatures26() { }

    static void initialize(KeyMapping.Category category, InputConstants.Type inputType) {
        FEATURES.clear();
        EmberFeatures26.inputType = inputType;
        register(category, inputType, "fps", "FPS Counter", InputConstants.KEY_F8, Mode.TOGGLE, true);
        register(category, inputType, "coords", "Coordinates", InputConstants.KEY_F9, Mode.TOGGLE, false);
        register(category, inputType, "keystrokes", "Keystrokes", InputConstants.KEY_F10, Mode.TOGGLE, false);
        register(category, inputType, "cps", "Click Speed", InputConstants.KEY_O, Mode.TOGGLE, false);
        register(category, inputType, "effects", "Effect Tracker", InputConstants.KEY_P, Mode.TOGGLE, false);
        register(category, inputType, "inventory", "Inventory Overview", InputConstants.KEY_F11, Mode.TOGGLE, false);
        register(category, inputType, "direction", "Direction HUD", InputConstants.KEY_F12, Mode.TOGGLE, false);
        register(category, inputType, "focus", "Focus Hold", InputConstants.KEY_R, Mode.HOLD, false);
    }

    private static void register(KeyMapping.Category category, InputConstants.Type inputType,
                                 String id, String name, int defaultKey, Mode mode, boolean enabled) {
        KeyMapping key = KeyMappingHelperBridge.register(new KeyMapping(
                "key.emberclient." + id, inputType, defaultKey, category));
        FEATURES.add(new Feature(id, name, key, mode, enabled));
    }

    static void tick() {
        for (Feature feature : FEATURES) {
            if (feature.mode != Mode.TOGGLE) continue;
            while (feature.key.consumeClick()) feature.toggled = !feature.toggled;
        }
    }

    static List<Feature> all() { return List.copyOf(FEATURES); }

    static Feature get(String id) {
        return FEATURES.stream().filter(feature -> feature.id.equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    static boolean enabled(String id) {
        Feature feature = get(id);
        return feature != null && feature.active();
    }

    static void toggle(String id) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) feature.toggled = !feature.toggled;
    }

    static boolean setMode(String id, Mode mode) {
        Feature feature = get(id);
        if (feature == null) return false;
        feature.mode = mode;
        return true;
    }

    static boolean bind(String id, String symbolicKey) {
        Feature feature = get(id);
        int keyCode = parseKey(symbolicKey);
        if (feature == null || keyCode < 0 || keyCode == InputConstants.KEY_F6 || keyCode == InputConstants.KEY_F7) {
            return false;
        }
        InputConstants.Key key = inputType.getOrCreate(keyCode);
        for (Feature other : FEATURES) {
            if (other != feature && keyName(other).equals(key.getDisplayName().getString())) return false;
        }
        feature.key.setKey(key);
        return true;
    }

    static String keyName(Feature feature) {
        return feature.key.getTranslatedKeyMessage().getString();
    }

    private static int parseKey(String value) {
        String key = value.toUpperCase(java.util.Locale.ROOT);
        if (key.length() == 1) {
            char character = key.charAt(0);
            if (character >= 'A' && character <= 'Z') return InputConstants.KEY_A + character - 'A';
            if (character >= '0' && character <= '9') return InputConstants.KEY_0 + character - '0';
        }
        if (key.matches("F([1-9]|1[0-2])")) {
            return InputConstants.KEY_F1 + Integer.parseInt(key.substring(1)) - 1;
        }
        return switch (key) {
            case "SPACE" -> InputConstants.KEY_SPACE;
            case "TAB" -> InputConstants.KEY_TAB;
            case "ESC", "ESCAPE" -> InputConstants.KEY_ESCAPE;
            case "ENTER" -> InputConstants.KEY_RETURN;
            case "UP" -> InputConstants.KEY_UP;
            case "DOWN" -> InputConstants.KEY_DOWN;
            case "LEFT" -> InputConstants.KEY_LEFT;
            case "RIGHT" -> InputConstants.KEY_RIGHT;
            case "LSHIFT" -> InputConstants.KEY_LSHIFT;
            case "RSHIFT" -> InputConstants.KEY_RSHIFT;
            case "LCTRL", "LCONTROL" -> InputConstants.KEY_LCONTROL;
            case "RCTRL", "RCONTROL" -> InputConstants.KEY_RCONTROL;
            case "LALT" -> InputConstants.KEY_LALT;
            case "RALT" -> InputConstants.KEY_RALT;
            default -> -1;
        };
    }

    static void set(String id, boolean enabled) {
        Feature feature = get(id);
        if (feature != null && feature.mode == Mode.TOGGLE) feature.toggled = enabled;
    }

    /** Bridge keeps Fabric's helper in the version adapter's dependency surface. */
    private static final class KeyMappingHelperBridge {
        static KeyMapping register(KeyMapping mapping) {
            return net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(mapping);
        }
    }
}
