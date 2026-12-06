package dev.emberclient.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import dev.emberclient.core.settings.Setting;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * First concrete Fabric adapter. It deliberately exposes only client-side
 * presentation utilities; game actions remain under the player's control.
 */
public final class EmberFabricClient implements ClientModInitializer {
    private static boolean rightShiftWasDown;
    private static final Setting<Boolean> FPS_HUD = new Setting<>(
            "hud.fps", "FPS counter", "Show the current frame rate",
            Boolean.class, true, value -> true
    );
    private static final Setting<Boolean> COORDINATES_HUD = new Setting<>(
            "hud.coordinates", "Coordinates", "Show the player's block position",
            Boolean.class, true, value -> true
    );

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
                Identifier.of("emberclient", "status_hud"),
                (context, tickCounter) -> renderHud(context)
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean rightShiftDown = GLFW.glfwGetKey(
                    client.getWindow().getHandle(),
                    GLFW.GLFW_KEY_RIGHT_SHIFT
            ) == GLFW.GLFW_PRESS;

            if (rightShiftDown && !rightShiftWasDown && client.currentScreen == null) {
                client.setScreen(new EmberClickScreen());
            }
            rightShiftWasDown = rightShiftDown;
        });
    }

    static boolean isFpsHudEnabled() {
        return FPS_HUD.value();
    }

    static boolean isCoordinatesHudEnabled() {
        return COORDINATES_HUD.value();
    }

    static void setFpsHudEnabled(boolean enabled) {
        FPS_HUD.setValue(enabled);
    }

    static void setCoordinatesHudEnabled(boolean enabled) {
        COORDINATES_HUD.setValue(enabled);
    }

    private static void renderHud(net.minecraft.client.gui.DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int y = 8;
        if (fpsHudEnabled) {
            context.drawTextWithShadow(
                    client.textRenderer,
                    "EMBER  |  " + client.getCurrentFps() + " FPS",
                    8,
                    y,
                    0xFFF2F5FA
            );
            y += 12;
        }

        if (coordinatesHudEnabled) {
            var position = client.player.getBlockPos();
            String coordinates = "XYZ  " + position.getX() + " / "
                    + position.getY() + " / " + position.getZ();
            context.drawTextWithShadow(
                    client.textRenderer,
                    coordinates,
                    8,
                    y,
                    0xFFB8C4D8
            );
        }
    }
}
