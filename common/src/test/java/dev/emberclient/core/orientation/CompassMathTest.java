package dev.emberclient.core.orientation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompassMathTest {
    @Test
    void resolvesAllEightCompassHeadings() {
        assertEquals("S", CompassMath.heading(0));
        assertEquals("SW", CompassMath.heading(45));
        assertEquals("W", CompassMath.heading(90));
        assertEquals("NW", CompassMath.heading(135));
        assertEquals("N", CompassMath.heading(180));
        assertEquals("NE", CompassMath.heading(225));
        assertEquals("E", CompassMath.heading(270));
        assertEquals("SE", CompassMath.heading(315));
    }

    @Test
    void normalizesNegativeAndWrappedYaw() {
        assertEquals(359, CompassMath.normalizedDegrees(-1));
        assertEquals(0, CompassMath.normalizedDegrees(360));
        assertEquals(1, CompassMath.normalizedDegrees(721));
    }

    @Test
    void providesCircularTicksAroundCurrentHeading() {
        assertEquals("N", CompassMath.tick(0, 4));
        assertEquals("SW", CompassMath.tick(0, 1));
        assertEquals("SE", CompassMath.tick(0, -1));
        assertEquals(8, CompassMath.tickCount());
    }

    @Test
    void handlesNonFiniteYawSafely() {
        assertEquals("S", CompassMath.heading(Float.NaN));
        assertEquals(0, CompassMath.normalizedDegrees(Float.POSITIVE_INFINITY));
    }
}
