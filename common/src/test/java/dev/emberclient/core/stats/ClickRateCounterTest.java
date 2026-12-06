package dev.emberclient.core.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClickRateCounterTest {
    @Test
    void countsClicksInsideRollingOneSecondWindow() {
        ClickRateCounter counter = new ClickRateCounter();
        counter.recordClick(100);
        counter.recordClick(400);
        counter.recordClick(900);

        assertEquals(3, counter.clicksPerSecond(1_000));
        assertEquals(2, counter.clicksPerSecond(1_100));
        assertEquals(0, counter.clicksPerSecond(1_901));
    }

    @Test
    void ignoresOutOfOrderTimestamps() {
        ClickRateCounter counter = new ClickRateCounter();
        counter.recordClick(500);
        counter.recordClick(400);

        assertEquals(1, counter.clicksPerSecond(500));
    }

    @Test
    void resetClearsTheWindow() {
        ClickRateCounter counter = new ClickRateCounter();
        counter.recordClick(100);
        counter.reset();

        assertEquals(0, counter.clicksPerSecond(200));
    }
}
