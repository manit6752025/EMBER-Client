package dev.emberclient.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Minecraft 26.3 adapter bootstrap. This version is unobfuscated and uses
 * SDL scancodes plus extracted GUI render state; it must not use GLFW.
 */
public final class EmberFabricClient26 implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("emberclient", "main"));
    private static KeyMapping toggleHud;
    private static KeyMapping openGui;
    private static boolean hudEnabled = true;

    static void toggleHud() { hudEnabled = !hudEnabled; }

    @Override
    public void onInitializeClient() {
        toggleHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.toggle_hud",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F6,
                CATEGORY
        ));

        openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.open_gui",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F7,
                CATEGORY
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHud.consumeClick()) hudEnabled = !hudEnabled;
            while (openGui.consumeClick()) client.gui.setScreen(new EmberClickScreen26());
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("emberclient", "status_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (!hudEnabled || client.player == null || client.gui.hud.isHidden()) return;
                    graphics.text(client.font, "EMBER  /  26.3", 8, 8, 0xFFF2F5FA, true);
                    graphics.text(client.font, "F6  ·  HUD " + (hudEnabled ? "ON" : "OFF"),
                            8, 21, 0xFFB69BFF, true);
                }
        );
    }
}
