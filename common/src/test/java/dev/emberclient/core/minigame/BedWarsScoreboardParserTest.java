package dev.emberclient.core.minigame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BedWarsScoreboardParserTest {
    private final BedWarsScoreboardParser parser = new BedWarsScoreboardParser();

    @Test
    void parsesVisibleResourcesBedsAndMatchClock() {
        var snapshot = parser.parse(List.of(
                "§cRed Bed: §a✓",
                "§9Blue Bed: DESTROYED",
                "Iron: 24",
                "Gold: 3",
                "Emeralds: 2",
                "Diamond II 01:45",
                "Kills: 4"
        ));

        assertEquals(BedWarsScoreboardParser.Phase.IN_GAME, snapshot.phase());
        assertEquals(105, snapshot.secondsRemaining().orElseThrow());
        assertEquals(24, snapshot.resources().get("iron"));
        assertEquals(3, snapshot.resources().get("gold"));
        assertEquals(2, snapshot.resources().get("emerald"));
        assertTrue(snapshot.bedAlive().get("red"));
        assertFalse(snapshot.bedAlive().get("blue"));
    }

    @Test
    void unknownFormatsRemainUnknownInsteadOfInventingState() {
        var snapshot = parser.parse(List.of("Welcome to the server", "Have fun!"));
        assertEquals(BedWarsScoreboardParser.Phase.UNKNOWN, snapshot.phase());
        assertTrue(snapshot.secondsRemaining().isEmpty());
        assertTrue(snapshot.resources().isEmpty());
        assertTrue(snapshot.bedAlive().isEmpty());
        assertEquals(4, snapshot.diagnostics().size());
        assertTrue(snapshot.diagnostics().get(0).contains("phase is unknown"));
    }

    @Test
    void stripsFormattingAndIgnoresNullOrBlankLines() {
        var snapshot = parser.parse(java.util.Arrays.asList(null, " ", "§aWaiting for players"));
        assertEquals(BedWarsScoreboardParser.Phase.WAITING, snapshot.phase());
        assertEquals(List.of("Waiting for players"), snapshot.normalizedLines());
        assertTrue(snapshot.diagnostics().contains("No valid match timer was detected."));
    }
}
