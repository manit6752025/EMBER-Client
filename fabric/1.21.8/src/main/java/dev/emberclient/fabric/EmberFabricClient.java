package dev.emberclient.fabric;

import dev.emberclient.core.settings.Setting;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Fabric entrypoint for EMBER's client-side presentation and controls. */
public final class EmberFabricClient implements ClientModInitializer {
    private static boolean rightShiftWasDown;
    private static final Map<Integer, Boolean> KEY_STATES = new HashMap<>();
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
        // Defaults are deliberately conservative; the user enables HUD modules.
        FPS_HUD.setValue(false);
        COORDINATES_HUD.setValue(false);

        HudElementRegistry.addLast(
                Identifier.of("emberclient", "status_hud"),
                (context, tickCounter) -> renderHud(context)
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = client.getWindow().getHandle();
            boolean rightShiftDown = keyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (rightShiftDown && !rightShiftWasDown && client.currentScreen == null) {
                client.setScreen(new EmberClickScreen());
            }
            rightShiftWasDown = rightShiftDown;

            pollToggleKey(window, GLFW.GLFW_KEY_F6, "fps");
            pollToggleKey(window, GLFW.GLFW_KEY_F7, "coords");
            pollToggleKey(window, GLFW.GLFW_KEY_F8, "keystrokes");
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.startsWith(".ember")) {
                return true;
            }
            handleCommand(message);
            return false;
        });
    }

    private static boolean keyDown(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    private static void pollToggleKey(long window, int key, String feature) {
        boolean down = keyDown(window, key);
        boolean wasDown = KEY_STATES.getOrDefault(key, false);
        if (down && !wasDown) {
            EmberFeatures.toggle(feature);
        }
        KEY_STATES.put(key, down);
    }

    private static void handleCommand(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        String[] args = raw.trim().split("\\s+");
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            client.player.sendMessage(Text.literal("§dEMBER §7commands: .ember clickgui open | .ember features | .ember toggle <id> | .ember on <id> | .ember off <id>"), false);
            return;
        }
        switch (args[1].toLowerCase()) {
            case "gui" -> client.setScreen(new EmberClickScreen());
            case "clickgui" -> {
                if (args.length > 2 && "open".equalsIgnoreCase(args[2])) client.setScreen(new EmberClickScreen());
                else client.player.sendMessage(Text.literal("§cUsage: .ember clickgui open"), false);
            }
            case "features", "list", "modules" -> {
                StringBuilder names = new StringBuilder("§dEMBER §7modules: ");
                for (EmberFeatures.Feature feature : EmberFeatures.all()) {
                    if (names.length() > 24) names.append("§7, ");
                    names.append("§f").append(feature.id);
                }
                client.player.sendMessage(Text.literal(names.toString()), false);
            }
            case "toggle", "on", "off" -> {
                if (args.length < 3) {
                    client.player.sendMessage(Text.literal("§cUsage: .ember " + args[1] + " <module>"), false);
                    return;
                }
                EmberFeatures.Feature feature = EmberFeatures.get(args[2]);
                if (feature == null || feature.mode == EmberFeatures.Mode.HOLD) {
                    client.player.sendMessage(Text.literal("§cUnknown or hold-only module: " + args[2]), false);
                    return;
                }
                if ("toggle".equalsIgnoreCase(args[1])) {
                    EmberFeatures.toggle(feature.id);
                } else {
                    EmberFeatures.set(feature.id, "on".equalsIgnoreCase(args[1]));
                }
                client.player.sendMessage(Text.literal("§dEMBER §f" + feature.name + " §7" + (feature.toggled ? "enabled" : "disabled")), false);
            }
            default -> client.player.sendMessage(Text.literal("§cUnknown command. Try .ember help"), false);
        }
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        long window = client.getWindow().getHandle();
        int y = 8;
        if (EmberFeatures.enabled("fps", window)) {
            context.drawTextWithShadow(client.textRenderer,
                    "EMBER  |  " + client.getCurrentFps() + " FPS", 8, y, 0xFFF2F5FA);
            y += 12;
        }
        if (EmberFeatures.enabled("coords", window)) {
            var position = client.player.getBlockPos();
            context.drawTextWithShadow(client.textRenderer,
                    "XYZ  " + position.getX() + " / " + position.getY() + " / " + position.getZ(),
                    8, y, 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("focus", window)) {
            context.drawTextWithShadow(client.textRenderer, "FOCUS", 8, y, 0xFFB69BFF);
        }
        if (EmberFeatures.enabled("keystrokes", window)) {
            renderKeystrokes(context, client, window);
        }
    }

    private static void renderKeystrokes(DrawContext context, MinecraftClient client, long window) {
        int x = 8;
        int y = client.getWindow().getScaledHeight() - 62;
        drawKey(context, client, x + 24, y, "W", keyDown(window, GLFW.GLFW_KEY_W));
        drawKey(context, client, x, y + 22, "A", keyDown(window, GLFW.GLFW_KEY_A));
        drawKey(context, client, x + 24, y + 22, "S", keyDown(window, GLFW.GLFW_KEY_S));
        drawKey(context, client, x + 48, y + 22, "D", keyDown(window, GLFW.GLFW_KEY_D));
        drawKey(context, client, x, y + 44, "LMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 48, y + 44, "RMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y, String label, boolean down) {
        int fill = down ? 0xFF7654C8 : 0xCC172033;
        context.fill(x, y, x + 22, y + 20, fill);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + 11, y + 6, 0xFFFFFFFF);
    }
}
