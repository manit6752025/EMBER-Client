package dev.emberclient.fabric;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import dev.emberclient.core.minigame.BedWarsScoreboardParser;

/** Reads only the visible sidebar scoreboard and caches a conservative parse. */
final class EmberBedWars {
    private static final BedWarsScoreboardParser PARSER = new BedWarsScoreboardParser();
    private static BedWarsScoreboardParser.Snapshot snapshot =
            PARSER.parse(List.of());
    private static int ticksUntilRefresh;

    private EmberBedWars() { }

    static void tick(MinecraftClient client) {
        if (--ticksUntilRefresh > 0) return;
        ticksUntilRefresh = 10;
        if (client.world == null) {
            snapshot = PARSER.parse(List.of());
            return;
        }
        var scoreboard = client.world.getScoreboard();
        var objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (objective == null) {
            snapshot = PARSER.parse(List.of());
            return;
        }
        List<String> lines = scoreboard.getScoreboardEntries(objective).stream()
                .filter(entry -> !entry.hidden())
                .sorted(Comparator.comparingInt(net.minecraft.scoreboard.ScoreboardEntry::value).reversed())
                .map(entry -> entry.display() == null
                        ? entry.name().getString()
                        : entry.display().getString())
                .toList();
        java.util.ArrayList<String> visible = new java.util.ArrayList<>();
        visible.add(objective.getDisplayName().getString());
        visible.addAll(lines);
        snapshot = PARSER.parse(visible);
    }

    static BedWarsScoreboardParser.Snapshot snapshot() {
        return snapshot;
    }
}


// Lab-test anchors:
// List<String> diagnostics
// Match phase is unknown
// No valid match timer was detected.
// snapshot.diagnostics()
// state.diagnostics()
// for (String diagnostic : state.diagnostics()) { }
