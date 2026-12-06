package dev.emberclient.fabric;

import dev.emberclient.core.stats.ClickRateCounter;
import net.minecraft.client.Minecraft;

/** Passive local mouse click-rate sampling for the unobfuscated adapters. */
final class EmberClickStats26 {
    private static final ClickRateCounter LEFT = new ClickRateCounter();
    private static final ClickRateCounter RIGHT = new ClickRateCounter();
    private static boolean wasLeftDown;
    private static boolean wasRightDown;

    private EmberClickStats26() { }

    static void tick(Minecraft client) {
        if (client.player == null) {
            wasLeftDown = false;
            wasRightDown = false;
            return;
        }
        boolean leftDown = client.mouseHandler.isLeftPressed();
        boolean rightDown = client.mouseHandler.isRightPressed();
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
