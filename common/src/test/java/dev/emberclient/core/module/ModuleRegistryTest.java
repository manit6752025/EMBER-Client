package dev.emberclient.core.module;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModuleRegistryTest {
    private static final class ExampleModule extends Module {
        ExampleModule(String id, ModuleCategory category) {
            super(id, id, "Test module", category);
        }
    }

    @Test
    void registersAndFindsModules() {
        ModuleRegistry registry = new ModuleRegistry();
        Module module = new ExampleModule("hud.coords", ModuleCategory.HUD);

        registry.register(module);

        assertSame(module, registry.find("hud.coords").orElseThrow());
        assertEquals(1, registry.inCategory(ModuleCategory.HUD).size());
    }

    @Test
    void rejectsDuplicateIds() {
        ModuleRegistry registry = new ModuleRegistry();
        registry.register(new ExampleModule("hud.coords", ModuleCategory.HUD));

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(new ExampleModule("hud.coords", ModuleCategory.HUD)));
    }

    @Test
    void modulesStartDisabled() {
        Module module = new ExampleModule("hud.coords", ModuleCategory.HUD);
        assertFalse(module.isEnabled());
        module.setEnabled(true);
        assertTrue(module.isEnabled());
        module.setEnabled(false);
        assertFalse(module.isEnabled());
    }
}
