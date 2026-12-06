package dev.emberclient.core.minigame;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conservative parser for scoreboard/chat text that is already visible to the
 * local player. It never queries server internals or fabricates missing state.
 */
public final class BedWarsScoreboardParser {
    private static final Pattern FORMATTING = Pattern.compile("§[0-9A-FK-ORa-fk-or]");
    private static final Pattern RESOURCE = Pattern.compile(
            "(?i)\\b(iron|gold|diamond|diamonds|emerald|emeralds)\\b\\s*[:x]?\\s*(\\d+)\\b");
    private static final Pattern TIME = Pattern.compile("\\b(\\d{1,2}):(\\d{2})\\b");
    private static final Pattern TEAM = Pattern.compile(
            "(?i)\\b(red|blue|green|yellow|aqua|white|pink|gray|grey)\\b");

    public enum Phase { WAITING, STARTING, IN_GAME, SUDDEN_DEATH, FINISHED, UNKNOWN }

    public record Snapshot(
            Phase phase,
            Optional<Integer> secondsRemaining,
            Map<String, Integer> resources,
            Map<String, Boolean> bedAlive,
            List<String> normalizedLines,
            List<String> diagnostics
    ) {
        public Snapshot {
            resources = Collections.unmodifiableMap(new LinkedHashMap<>(resources));
            bedAlive = Collections.unmodifiableMap(new LinkedHashMap<>(bedAlive));
            normalizedLines = List.copyOf(normalizedLines);
            diagnostics = List.copyOf(diagnostics);
        }
    }

    public Snapshot parse(List<String> visibleLines) {
        if (visibleLines == null) throw new IllegalArgumentException("visibleLines must not be null");
        List<String> lines = visibleLines.stream()
                .filter(java.util.Objects::nonNull)
                .map(BedWarsScoreboardParser::normalize)
                .filter(line -> !line.isBlank())
                .toList();

        String joined = String.join("\n", lines).toLowerCase(Locale.ROOT);
        Phase phase = detectPhase(joined);
        Optional<Integer> remaining = detectTime(lines);
        Map<String, Integer> resources = detectResources(lines);
        Map<String, Boolean> beds = detectBeds(lines);
        List<String> diagnostics = new java.util.ArrayList<>();
        if (lines.isEmpty()) diagnostics.add("No visible scoreboard lines were available.");
        else {
            if (phase == Phase.UNKNOWN) diagnostics.add("Match phase is unknown; the visible scoreboard did not match a known template.");
            if (remaining.isEmpty()) diagnostics.add("No valid match timer was detected.");
            if (resources.isEmpty()) diagnostics.add("No supported resource counters were detected.");
            if (beds.isEmpty()) diagnostics.add("No explicit team bed states were detected.");
        }
        return new Snapshot(phase, remaining, resources, beds, lines, diagnostics);
    }

    private static String normalize(String line) {
        return FORMATTING.matcher(line).replaceAll("").replaceAll("\\s+", " ").trim();
    }

    private static Phase detectPhase(String text) {
        if (containsAny(text, "victory", "game over", "match ended", "you won", "you lost")) return Phase.FINISHED;
        if (containsAny(text, "sudden death", "bed destruction", "bed gone")) return Phase.SUDDEN_DEATH;
        if (containsAny(text, "waiting for players", "waiting...")) return Phase.WAITING;
        if (containsAny(text, "starting in", "game starts in", "starting soon")) return Phase.STARTING;
        if (containsAny(text, "diamond ii", "diamond iii", "emerald ii", "emerald iii", "beds", "kills")) return Phase.IN_GAME;
        return Phase.UNKNOWN;
    }

    private static boolean containsAny(String text, String... values) {
        for (String value : values) if (text.contains(value)) return true;
        return false;
    }

    private static Optional<Integer> detectTime(List<String> lines) {
        for (String line : lines) {
            Matcher matcher = TIME.matcher(line);
            if (matcher.find()) {
                int minutes = Integer.parseInt(matcher.group(1));
                int seconds = Integer.parseInt(matcher.group(2));
                if (seconds < 60) return Optional.of(minutes * 60 + seconds);
            }
        }
        return Optional.empty();
    }

    private static Map<String, Integer> detectResources(List<String> lines) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String line : lines) {
            Matcher matcher = RESOURCE.matcher(line);
            while (matcher.find()) {
                String key = matcher.group(1).toLowerCase(Locale.ROOT);
                if (key.endsWith("s")) key = key.substring(0, key.length() - 1);
                try {
                    result.put(key, Integer.parseInt(matcher.group(2)));
                } catch (NumberFormatException ignored) {
                    // Ignore malformed or overflowing scoreboard values.
                }
            }
        }
        return result;
    }

    private static Map<String, Boolean> detectBeds(List<String> lines) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            Matcher matcher = TEAM.matcher(line);
            if (!matcher.find() || !containsAny(lower, "bed", "eliminated", "alive")) continue;
            String team = matcher.group(1).toLowerCase(Locale.ROOT);
            if ("grey".equals(team)) team = "gray";
            boolean destroyed = containsAny(lower, "destroyed", "eliminated", "✗", "✘", "☠");
            boolean alive = !destroyed && containsAny(lower, "bed", "alive", "✓", "✔");
            if (alive || destroyed) result.put(team, alive);
        }
        return result;
    }
}
