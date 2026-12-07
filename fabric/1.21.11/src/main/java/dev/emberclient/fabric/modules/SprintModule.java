package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import net.minecraft.client.MinecraftClient;

public final class SprintModule extends Module {

    public SprintModule() { super("sprint", "Sprint", "Permanent sprint", ModuleCategory.MOVEMENT); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.player.forwardSpeed > 0
                && !client.player.isSneaking()
                && client.player.getHungerManager().getFoodLevel() > 6) {
            client.player.setSprinting(true);
        }
    }
}
