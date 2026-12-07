package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;

public final class SpeedModule extends Module {
    public final Setting<Double> multiplier = add(Setting.number("mult", "Multiplier", 1.12, 1.0, 2.0));

    public SpeedModule() { super("speed", "Speed", "Airborne strafe boost", ModuleCategory.MOVEMENT); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.player.isOnGround() || client.player.isFallFlying()) return;
        var velocity = client.player.getVelocity();
        if (velocity.horizontalLength() < 0.01) return;
        double factor = multiplier.value();
        client.player.setVelocity(velocity.x * factor, velocity.y, velocity.z * factor);
    }
}
