package dev.emberclient.core.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionStatsTest {
    @Test
    void recordsSessionEventsAndCalculatesRatio() {
        SessionStats stats = new SessionStats();
        stats.recordKill();
        stats.recordKill();
        stats.recordDeath();
        stats.recordWin();

        SessionStats.Snapshot snapshot = stats.snapshot();
        assertEquals(2, snapshot.kills());
        assertEquals(1, snapshot.deaths());
        assertEquals(1, snapshot.wins());
        assertEquals(0, snapshot.losses());
        assertEquals(2.0, snapshot.killDeathRatio());
    }

    @Test
    void zeroDeathsDoesNotDivideByZero() {
        SessionStats stats = new SessionStats();
        stats.recordKill();
        assertEquals(1.0, stats.snapshot().killDeathRatio());
    }
}
