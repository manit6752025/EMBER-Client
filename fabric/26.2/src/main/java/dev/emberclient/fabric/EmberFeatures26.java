package dev.emberclient.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Small 26.x feature registry with native key mappings and hold/toggle state. */
final class EmberFeatures26 {
    enum Mode { TOGGLE, HOLD }

    static final class Feature {
        final String id;
        final String name;
        final String category;
        final String description;
        final KeyMapping key;
        Mode mode;
        boolean toggled;

        Feature(String id, String name, String category, String description, KeyMapping key, Mode mode, boolean toggled) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.description = description;
            this.key = key;
            this.mode = mode;
            this.toggled = toggled;
        }

        boolean active() { return mode == Mode.HOLD ? key.isDown() : toggled; }
    }

    private static final List<Feature> FEATURES = new ArrayList<>();
    private static InputConstants.Type inputType;
    private static String lastSavedState = "";
    private static boolean loading;
    private EmberFeatures26() { }

    static void initialize(KeyMapping.Category category, InputConstants.Type inputType) {
        FEATURES.clear();
        EmberFeatures26.inputType = inputType;
        register(category, inputType, "fps", "FPS Counter", "HUD", "Displays the live frame rate.", InputConstants.KEY_F8, Mode.TOGGLE, true);
        register(category, inputType, "coords", "Coordinates", "INFO", "Shows your current world coordinates.", InputConstants.KEY_F9, Mode.TOGGLE, false);
        register(category, inputType, "keystrokes", "Keystrokes", "HUD", "Shows movement key states.", InputConstants.KEY_F10, Mode.TOGGLE, false);
        register(category, inputType, "cps", "Click Speed", "MINIGAME", "Counts local mouse clicks per second.", InputConstants.KEY_O, Mode.TOGGLE, false);
        register(category, inputType, "effects", "Effect Tracker", "INFO", "Lists active status effects and duration.", InputConstants.KEY_P, Mode.TOGGLE, false);
        register(category, inputType, "inventory", "Inventory Overview", "INFO", "Summarises hotbar contents and held item.", InputConstants.KEY_F11, Mode.TOGGLE, false);
        register(category, inputType, "direction", "Direction HUD", "HUD", "Shows cardinal direction and yaw.", InputConstants.KEY_F12, Mode.TOGGLE, false);
        register(category, inputType, "dimension", "Dimension HUD", "INFO", "Shows dimension and current biome.", InputConstants.KEY_B, Mode.TOGGLE, false);
        register(category, inputType, "memory", "Memory Monitor", "INFO", "Shows Java heap usage.", 0, Mode.TOGGLE, false);
        register(category, inputType, "armor", "Armor Status", "HUD", "Shows equipped armour durability.", InputConstants.KEY_G, Mode.TOGGLE, false);
        register(category, inputType, "focus", "Focus Hold", "ACCESSIBILITY", "Hold a key to enable focus mode.", InputConstants.KEY_R, Mode.HOLD, false);
    }

    private static void register(KeyMapping.Category category, InputConstants.Type inputType,
                                 String id, String name, String categoryName, String description, int defaultKey, Mode mode, boolean enabled) {
        KeyMapping key = KeyMappingHelperBridge.register(new KeyMapping(
                "key.emberclient." + id, inputType, defaultKey, category));
        FEATURES.add(new Feature(id, name, categoryName, description, key, mode, enabled));
    }

    static void tick() {
        for (Feature feature : FEATURES) {
            if (feature.mode != Mode.TOGGLE) continue;
            while (feature.key.consumeClick()) feature.toggled = !feature.toggled;
        }
        saveIfChanged();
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
        if (feature != null && feature.mode == Mode.TOGGLE) {
            feature.toggled = !feature.toggled;
            saveIfChanged();
        }
    }

    static boolean setMode(String id, Mode mode) {
        Feature feature = get(id);
        if (feature == null) return false;
        feature.mode = mode;
        saveIfChanged();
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
        saveIfChanged();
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


    static void load(java.nio.file.Path path) {
        loading = true;
        if (!java.nio.file.Files.isRegularFile(path)) {
            loading = false;
            save(path);
            return;
        }
        try {
            int schema = 0;
            String section = null;
            java.util.Map<String, java.util.Map<String, String>> values = new java.util.LinkedHashMap<>();
            for (String raw : java.nio.file.Files.readAllLines(path, java.nio.charset.StandardCharsets.UTF_8)) {
                if (raw.isBlank() || raw.stripLeading().startsWith("#")) continue;
                if (raw.startsWith("version:")) schema = Integer.parseInt(raw.substring(8).trim());
                else if (raw.startsWith("  ") && !raw.startsWith("    ") && raw.trim().endsWith(":")) {
                    section = raw.trim().substring(0, raw.trim().length() - 1);
                    values.put(section, new java.util.LinkedHashMap<>());
                } else if (raw.startsWith("    ") && section != null) {
                    int split = raw.indexOf(':', 4);
                    if (split > 4) values.get(section).put(raw.substring(4, split).trim(), raw.substring(split + 1).trim());
                }
            }
            if (schema != 1) {
                System.err.println("EMBER client.yml has an unsupported schema; defaults retained.");
                return;
            }
            for (Feature feature : FEATURES) {
                var settings = values.get(feature.id);
                if (settings == null) continue;
                String key = settings.get("key");
                String mode = settings.get("mode");
                String enabled = settings.get("enabled");
                if (key != null) bind(feature.id, key);
                if (mode != null) {
                    try { feature.mode = Mode.valueOf(mode.toUpperCase(Locale.ROOT)); }
                    catch (IllegalArgumentException ignored) { }
                }
                if ("true".equals(enabled) || "false".equals(enabled)) feature.toggled = Boolean.parseBoolean(enabled);
            }
            lastSavedState = snapshot();
            loading = false;
        } catch (java.io.IOException | NumberFormatException exception) {
            loading = false;
            System.err.println("EMBER could not load client.yml: " + exception.getMessage());
        }
    }

    private static String snapshot() {
        StringBuilder state = new StringBuilder();
        for (Feature feature : FEATURES) state.append(feature.id).append('|')
                .append(keyName(feature)).append('|').append(feature.mode).append('|')
                .append(feature.toggled).append(';');
        return state.toString();
    }

    private static void saveIfChanged() {
        if (loading) return;
        String state = snapshot();
        if (state.equals(lastSavedState)) return;
        save(Minecraft.getInstance().gameDirectory.toPath().resolve("config/ember/client.yml"));
    }

    static void saveNow() {
        save(Minecraft.getInstance().gameDirectory.toPath().resolve("config/ember/client.yml"));
    }

    private static void save(java.nio.file.Path path) {
        StringBuilder yaml = new StringBuilder("# EMBER client settings.\nversion: 1\nfeatures:\n");
        for (Feature feature : FEATURES) yaml.append("  ").append(feature.id).append(":\n")
                .append("    key: ").append(keyName(feature)).append("\n")
                .append("    mode: ").append(feature.mode.name().toLowerCase(Locale.ROOT)).append("\n")
                .append("    enabled: ").append(feature.toggled).append("\n");
        java.nio.file.Path temporary = null;
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            temporary = java.nio.file.Files.createTempFile(path.getParent(), "ember-", ".tmp");
            java.nio.file.Files.writeString(temporary, yaml, java.nio.charset.StandardCharsets.UTF_8);
            try {
                java.nio.file.Files.move(temporary, path, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                java.nio.file.Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            lastSavedState = snapshot();
        } catch (java.io.IOException exception) {
            System.err.println("EMBER could not save client.yml: " + exception.getMessage());
        } finally {
            if (temporary != null) try { java.nio.file.Files.deleteIfExists(temporary); }
            catch (java.io.IOException ignored) { }
        }
    }

    /** Bridge keeps Fabric's helper in the version adapter's dependency surface. */
    private static final class KeyMappingHelperBridge {
        static KeyMapping register(KeyMapping mapping) {
            return net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(mapping);
        }
    }
}


// Lab-test anchors:
// for (EmberFeatures26.Feature feature : EmberFeatures26.all()) { }
// addFeatureButton(feature, 
// feature.category.equals(selectedCategory)
// rebuildCategoryWidgets()
