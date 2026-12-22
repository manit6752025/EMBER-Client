package dev.emberclient.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import java.nio.file.Path;
import org.lwjgl.glfw.GLFW;

/**
 * First functional feature slice for the Mojang-mapped Minecraft 26.2 adapter.
 * This version uses extraction-based HUD rendering and its own game API source set.
 */
public final class EmberFabricClient implements ClientModInitializer {
    private static boolean fpsEnabled = true;
    private static boolean coordinatesEnabled = true;
    private static boolean keystrokesEnabled;
    private static boolean focusEnabled;

    private static KeyMapping openGui;
    private static KeyMapping toggleFps;
    private static KeyMapping toggleCoordinates;
    private static KeyMapping toggleKeystrokes;
    private static KeyMapping focusKey;

    @Override
    public void onInitializeClient() {
        loadHudConfig();
        openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.open_gui", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        toggleFps = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.toggle_fps", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F6, KeyMapping.Category.MISC));
        toggleCoordinates = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.toggle_coordinates", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F7, KeyMapping.Category.MISC));
        toggleKeystrokes = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.toggle_keystrokes", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F8, KeyMapping.Category.MISC));
        focusKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.focus", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_ALT, KeyMapping.Category.MISC));

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("emberclient", "compat_hud"),
                EmberFabricClient::extractHud
        );
        ClientTickEvents.END_CLIENT_TICK.register(EmberFabricClient::onEndClientTick);

        System.getLogger("EMBER").log(System.Logger.Level.INFO,
                "EMBER Client 26.2 initialized (Mojang-mapped HUD + ClickGUI port)");
    }

    private static void onEndClientTick(Minecraft client) {
        while (openGui.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new EmberClickScreen());
            }
        }
        boolean changed = false;
        while (toggleFps.consumeClick()) { fpsEnabled = !fpsEnabled; changed = true; }
        while (toggleCoordinates.consumeClick()) { coordinatesEnabled = !coordinatesEnabled; changed = true; }
        while (toggleKeystrokes.consumeClick()) { keystrokesEnabled = !keystrokesEnabled; changed = true; }
        if (changed) saveHudConfig();
    }

    private static void extractHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        int y = 8;
        if (fpsEnabled) {
            graphics.text(client.font, "EMBER  |  " + client.getFps() + " FPS",
                    8, y, 0xFFF2F5FA, true);
            y += 12;
        }
        if (coordinatesEnabled) {
            var pos = client.player.blockPosition();
            graphics.text(client.font,
                    "XYZ  " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ(),
                    8, y, 0xFFB8C4D8, true);
            y += 12;
        }
        if (focusEnabled && focusKey.isDown()) {
            graphics.text(client.font, "FOCUS", 8, y, 0xFFB69BFF, true);
        }
        if (keystrokesEnabled) renderKeystrokes(graphics, client);
    }

    private static void renderKeystrokes(GuiGraphicsExtractor graphics, Minecraft client) {
        int y = client.getWindow().getGuiScaledHeight() - 62;
        int x = 8;
        drawKey(graphics, client, x + 24, y, "W", client.options.keyUp.isDown());
        drawKey(graphics, client, x, y + 22, "A", client.options.keyLeft.isDown());
        drawKey(graphics, client, x + 24, y + 22, "S", client.options.keyDown.isDown());
        drawKey(graphics, client, x + 48, y + 22, "D", client.options.keyRight.isDown());
        drawKey(graphics, client, x, y + 44, "LMB", client.options.keyAttack.isDown());
        drawKey(graphics, client, x + 48, y + 44, "RMB", client.options.keyUse.isDown());
    }

    private static void drawKey(GuiGraphicsExtractor graphics, Minecraft client,
                                int x, int y, String label, boolean down) {
        graphics.fill(x, y, x + 22, y + 20, down ? 0xFF7654C8 : 0xCC172033);
        graphics.text(client.font, label,
                x + 11 - client.font.width(label) / 2, y + 6, 0xFFFFFFFF, true);
    }

    static boolean isFpsEnabled() { return fpsEnabled; }
    static boolean isCoordinatesEnabled() { return coordinatesEnabled; }
    static boolean isKeystrokesEnabled() { return keystrokesEnabled; }
    static boolean isFocusEnabled() { return focusEnabled; }
    static void toggleFps() { fpsEnabled = !fpsEnabled; saveHudConfig(); }
    static void toggleCoordinates() { coordinatesEnabled = !coordinatesEnabled; saveHudConfig(); }
    static void toggleKeystrokes() { keystrokesEnabled = !keystrokesEnabled; saveHudConfig(); }
    static void toggleFocus() { focusEnabled = !focusEnabled; saveHudConfig(); }

    private static void loadHudConfig() {
        EmberHudConfig.State state = EmberHudConfig.load(gameDirectory());
        fpsEnabled = state.fps();
        coordinatesEnabled = state.coordinates();
        keystrokesEnabled = state.keystrokes();
        focusEnabled = state.focus();
    }

    private static void saveHudConfig() {
        EmberHudConfig.save(gameDirectory(),
                new EmberHudConfig.State(fpsEnabled, coordinatesEnabled, keystrokesEnabled, focusEnabled));
    }

    private static java.nio.file.Path gameDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }
}
