package dev.emberclient.fabric;

import dev.emberclient.core.stats.SessionStats;
import net.minecraft.client.MinecraftClient;

/** Tracks simple local session timing and observed local-player deaths. */
final class EmberSessionTracker {
    private static final SessionStats STATS = new SessionStats();
    private static final long STARTED_AT = System.nanoTime();
    private static boolean wasDead;

    private EmberSessionTracker() { }

    static void tick(MinecraftClient client) {
        if (client.player == null) {
            wasDead = false;
            return;
        }
        boolean dead = client.player.getHealth() <= 0.0F;
        if (dead && !wasDead) STATS.recordDeath();
        wasDead = dead;
    }

    static SessionStats.Snapshot snapshot() {
        return STATS.snapshot();
    }

    static long elapsedSeconds() {
        return Math.max(0, (System.nanoTime() - STARTED_AT) / 1_000_000_000L);
    }
}
