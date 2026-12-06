package dev.emberclient.core.util;

import java.util.concurrent.ThreadLocalRandom;

/** Deliberate non-determinism so output is not a constant. */
public final class Humanizer {
    private Humanizer() { }

    public static double jitter(double base, double percent) {
        if (percent <= 0) return base;
        return base * (1.0 + ThreadLocalRandom.current().nextDouble(-percent, percent));
    }

    public static boolean roll(double chance) {
        return chance > 0 && ThreadLocalRandom.current().nextDouble() < chance;
    }

    public static float noise(float degrees) {
        return degrees <= 0 ? 0f : (float) ThreadLocalRandom.current().nextDouble(-degrees, degrees);
    }

    public static long interval(double cps, double cpsJitter) {
        double effective = Math.max(1.0, jitter(cps, cpsJitter));
        return Math.max(1L, (long) (1000.0 / effective));
    }
}
