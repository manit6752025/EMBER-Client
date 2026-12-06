package dev.emberclient.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Minecraft 26.3 adapter bootstrap. This version has a separate source set
 * because it is unobfuscated and uses SDL plus extracted GUI render state.
 */
public final class EmberFabricClient26 implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("emberclient", "bootstrap_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player == null || client.gui.hud.isHidden()) return;
                    graphics.text(client.font, "EMBER  /  26.3", 8, 8, 0xFFF2F5FA, true);
                }
        );
    }
}
