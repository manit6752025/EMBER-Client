package dev.emberclient.fabric;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * First functional feature port for the Yarn-mapped Minecraft 1.21.9 adapter.
 *
 * This intentionally starts with local HUD utilities and a real toggle screen.
 * More complex 1.21.8 modules will be ported after their per-version API
 * boundaries have been migrated and tested.
 */
public final class EmberFabricClient implements ClientModInitializer {
    private static final Map<Integer, Boolean> KEY_STATES = new HashMap<>();

    private static boolean fpsEnabled = true;
    private static boolean coordinatesEnabled = true;
    private static boolean keystrokesEnabled = false;
    private static boolean focusEnabled = false;

    @Override
    public void onInitializeClient() {
        loadHudConfig();
        HudElementRegistry.addLast(
                Identifier.of("emberclient", "compat_hud"),
                (context, tickCounter) -> renderHud(context)
        );

        ClientTickEvents.END_CLIENT_TICK.register(EmberFabricClient::onEndClientTick);

        System.getLogger("EMBER").log(
                System.Logger.Level.INFO,
                "EMBER 1.21.9 client initialized (HUD + ClickGUI compatibility port)"
        );
    }

    private static void onEndClientTick(MinecraftClient client) {
        long window = client.getWindow().getHandle();

        boolean openGui = wasPressed(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        boolean toggleFps = wasPressed(window, GLFW.GLFW_KEY_F6);
        boolean toggleCoordinates = wasPressed(window, GLFW.GLFW_KEY_F7);
        boolean toggleKeystrokes = wasPressed(window, GLFW.GLFW_KEY_F8);

        if (client.currentScreen != null) {
            return;
        }

        if (openGui) {
            client.setScreen(new EmberClickScreen());
            return;
        }
        boolean changed = false;
        if (toggleFps) { fpsEnabled = !fpsEnabled; changed = true; }
        if (toggleCoordinates) { coordinatesEnabled = !coordinatesEnabled; changed = true; }
        if (toggleKeystrokes) { keystrokesEnabled = !keystrokesEnabled; changed = true; }
        if (changed) saveHudConfig();
    }

    private static boolean wasPressed(long window, int key) {
        boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
        boolean previouslyDown = KEY_STATES.getOrDefault(key, false);
        KEY_STATES.put(key, down);
        return down && !previouslyDown;
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int y = 8;
        if (fpsEnabled) {
            context.drawTextWithShadow(
                    client.textRenderer,
                    "EMBER  |  " + client.getCurrentFps() + " FPS",
                    8, y, 0xFFF2F5FA
            );
            y += 12;
        }

        if (coordinatesEnabled) {
            var position = client.player.getBlockPos();
            context.drawTextWithShadow(
                    client.textRenderer,
                    "XYZ  " + position.getX() + " / " + position.getY() + " / " + position.getZ(),
                    8, y, 0xFFB8C4D8
            );
        }

        if (focusEnabled && isKeyDown(client, GLFW.GLFW_KEY_LEFT_ALT)) {
            context.drawTextWithShadow(client.textRenderer, "FOCUS", 8, y + 14, 0xFFB69BFF);
        }

        if (keystrokesEnabled) {
            renderKeystrokes(context, client);
        }
    }

    private static void renderKeystrokes(DrawContext context, MinecraftClient client) {
        long window = client.getWindow().getHandle();
        int x = 8;
        int y = client.getWindow().getScaledHeight() - 68;

        drawKey(context, client, x + 24, y, "W", isKeyDown(window, GLFW.GLFW_KEY_W));
        drawKey(context, client, x, y + 22, "A", isKeyDown(window, GLFW.GLFW_KEY_A));
        drawKey(context, client, x + 24, y + 22, "S", isKeyDown(window, GLFW.GLFW_KEY_S));
        drawKey(context, client, x + 48, y + 22, "D", isKeyDown(window, GLFW.GLFW_KEY_D));
        drawKey(context, client, x, y + 44, "LMB",
                GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 48, y + 44, "RMB",
                GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    private static void drawKey(DrawContext context, MinecraftClient client,
                                int x, int y, String label, boolean down) {
        context.fill(x, y, x + 22, y + 20, down ? 0xFF7654C8 : 0xCC172033);
        context.drawCenteredTextWithShadow(
                client.textRenderer,
                net.minecraft.text.Text.literal(label),
                x + 11, y + 6, 0xFFFFFFFF
        );
    }

    private static boolean isKeyDown(MinecraftClient client, int key) {
        return isKeyDown(client.getWindow().getHandle(), key);
    }

    private static boolean isKeyDown(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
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
        return MinecraftClient.getInstance().runDirectory.toPath();
    }
}
