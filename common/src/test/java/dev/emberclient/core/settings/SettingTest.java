package dev.emberclient.core.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingTest {
    @Test
    void startsAtDefaultAndCanBeChangedAndReset() {
        Setting<Boolean> setting = new Setting<>(
                "hud.fps", "FPS counter", "Show the FPS counter",
                Boolean.class, true, value -> true
        );

        assertTrue(setting.value());
        assertTrue(setting.isDefault());

        setting.setValue(false);
        assertFalse(setting.value());
        assertFalse(setting.isDefault());

        setting.reset();
        assertTrue(setting.value());
        assertTrue(setting.isDefault());
    }

    @Test
    void rejectsValuesOutsideTheConfiguredRange() {
        Setting<Integer> scale = new Setting<>(
                "hud.scale", "HUD scale", "Scale percentage",
                Integer.class, 100, value -> value >= 50 && value <= 200
        );

        assertThrows(IllegalArgumentException.class, () -> scale.setValue(201));
        assertEquals(100, scale.value());
    }

    @Test
    void rejectsInvalidDefaults() {
        assertThrows(IllegalArgumentException.class, () -> new Setting<>(
                "hud.scale", "HUD scale", "Scale percentage",
                Integer.class, 10, value -> value >= 50 && value <= 200
        ));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void checksRuntimeValueType() {
        Setting raw = new Setting<>(
                "hud.enabled", "HUD enabled", "Enable HUD",
                Boolean.class, true, value -> true
        );

        assertThrows(IllegalArgumentException.class, () -> raw.setValue("yes"));
        assertEquals(Boolean.TRUE, raw.value());
    }
}
