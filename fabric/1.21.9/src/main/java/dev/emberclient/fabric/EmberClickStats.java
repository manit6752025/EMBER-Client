package dev.emberclient.fabric;

import dev.emberclient.core.stats.ClickRateCounter;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Passive local mouse-click statistics; never generates or modifies input. */
final class EmberClickStats {
    private static final ClickRateCounter LEFT = new ClickRateCounter();
    private static final ClickRateCounter RIGHT = new ClickRateCounter();
    private static boolean wasLeftDown;
    private static boolean wasRightDown;

    private EmberClickStats() { }

    static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) {
            wasLeftDown = false;
            wasRightDown = false;
            return;
        }
        long window = client.getWindow().getHandle();
        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
        boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (leftDown && !wasLeftDown) LEFT.recordClick(now);
        if (rightDown && !wasRightDown) RIGHT.recordClick(now);
        wasLeftDown = leftDown;
        wasRightDown = rightDown;
    }

    static String label() {
        long now = System.currentTimeMillis();
        return "CPS  L " + LEFT.clicksPerSecond(now) + "  R " + RIGHT.clicksPerSecond(now);
    }
}
