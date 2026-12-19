package dev.emberclient.core.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingTest {
    @Test
    void startsAtDefaultAndCanBeChangedAndReset() {
        Setting<Boolean> setting = Setting.bool("hud.fps", "FPS counter", true);
        assertTrue(setting.value());
        setting.set(false);
        assertFalse(setting.value());
        setting.reset();
        assertTrue(setting.value());
    }

    @Test
    void rejectsValuesOutsideTheConfiguredRange() {
        Setting<Double> scale = Setting.number("hud.scale", "HUD scale", 100.0, 50.0, 200.0);
        assertThrows(IllegalArgumentException.class, () -> scale.set(201.0));
        assertEquals(100.0, scale.value());
    }

    @Test
    void rejectsInvalidDefaults() {
        assertThrows(IllegalArgumentException.class,
                () -> Setting.number("hud.scale", "HUD scale", 10.0, 50.0, 200.0));
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void checksRuntimeValueType() {
        Setting raw = Setting.bool("hud.enabled", "HUD enabled", true);
        assertThrows(IllegalArgumentException.class, () -> raw.set("yes"));
        assertEquals(Boolean.TRUE, raw.value());
    }
}
