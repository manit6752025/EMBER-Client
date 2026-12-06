package dev.emberclient.core.orientation;

/** Shared, deterministic compass calculations for Minecraft yaw values. */
public final class CompassMath {
    private static final String[] HEADINGS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private CompassMath() { }

    /** Returns the nearest of the eight compass headings for Minecraft yaw. */
    public static String heading(float yawDegrees) {
        return HEADINGS[headingIndex(yawDegrees)];
    }

    /** Returns a stable index in [0, 7], with Minecraft yaw 0 facing south. */
    public static int headingIndex(float yawDegrees) {
        if (!Float.isFinite(yawDegrees)) return 4;
        return Math.floorMod((int) Math.floor((yawDegrees + 22.5f) / 45.0f) + 4, 8);
    }

    /** Normalizes yaw to an integer in [0, 359]. */
    public static int normalizedDegrees(float yawDegrees) {
        if (!Float.isFinite(yawDegrees)) return 0;
        return Math.floorMod(Math.round(yawDegrees), 360);
    }

    /** Returns the compass tick at an offset from the current heading. */
    public static String tick(float yawDegrees, int offset) {
        return HEADINGS[Math.floorMod(headingIndex(yawDegrees) + offset, HEADINGS.length)];
    }

    public static int tickCount() {
        return HEADINGS.length;
    }
}
