package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;

public final class StepModule extends Module {
    public final Setting<Double> height = add(Setting.number("height", "Height", 1.0, 0.6, 2.0));

    private float original = 0.6f;

    public StepModule() { super("step", "Step", "Instant block ascent", ModuleCategory.MOVEMENT); }

    @Override protected void onEnable() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) { original = player.getStepHeight(); player.setStepHeight(height.value().floatValue()); }
    }

    @Override public void onTick() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.setStepHeight(height.value().floatValue());
    }

    @Override protected void onDisable() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.setStepHeight(original);
    }
}
