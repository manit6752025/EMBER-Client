package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

public final class StepModule extends Module {
    public final Setting<Double> height = add(Setting.number("height", "Height", 1.0, 0.6, 2.0));

    private double original = 0.6;

    public StepModule() { super("step", "Step", "Instant block ascent", ModuleCategory.MOVEMENT); }

    private EntityAttributeInstance stepHeightAttribute() {
        var player = MinecraftClient.getInstance().player;
        return player == null ? null : player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
    }

    @Override protected void onEnable() {
        var attribute = stepHeightAttribute();
        if (attribute != null) {
            original = attribute.getBaseValue();
            attribute.setBaseValue(height.value());
        }
    }

    @Override public void onTick() {
        var attribute = stepHeightAttribute();
        if (attribute != null) attribute.setBaseValue(height.value());
    }

    @Override protected void onDisable() {
        var attribute = stepHeightAttribute();
        if (attribute != null) attribute.setBaseValue(original);
    }
}
