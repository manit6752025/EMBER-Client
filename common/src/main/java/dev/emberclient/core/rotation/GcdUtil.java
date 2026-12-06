package dev.emberclient.core.rotation;

/**
 * Vanilla mouse rotation is quantized to a sensitivity-derived grid.
 * Sending sub-grid deltas is the loudest silent-rotation signature.
 */
public final class GcdUtil {
    private static double sensitivity = 0.5;

    public static void setSensitivity(double value) {
        sensitivity = Math.max(0.0, Math.min(1.0, value));
    }

    public static double gcd() {
        double scaled = sensitivity * 0.6 + 0.2;
        return scaled * scaled * scaled * 8.0 * 0.15;
    }

    public static float quantize(float from, float to) {
        double grid = gcd();
        if (grid <= 1.0E-6) return to;
        return (float) (from + Math.round((to - from) / grid) * grid);
    }
}
