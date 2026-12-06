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
    private EmberFeatures26() { }

    static void initialize(KeyMapping.Category category, InputConstants.Type inputType) {
        FEATURES.clear();
        register(category, inputType, "fps", "FPS Counter", InputConstants.KEY_F8, Mode.TOGGLE, true);
        register(category, inputType, "coords", "Coordinates", InputConstants.KEY_F9, Mode.TOGGLE, false);
        register(category, inputType, "keystrokes", "Keystrokes", InputConstants.KEY_F10, Mode.TOGGLE, false);
        register(category, inputType, "cps", "Click Speed", InputConstants.KEY_F5, Mode.TOGGLE, false);
        register(category, inputType, "effects", "Effect Tracker", InputConstants.KEY_F4, Mode.TOGGLE, false);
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
