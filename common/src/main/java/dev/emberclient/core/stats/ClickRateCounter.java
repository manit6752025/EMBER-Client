package dev.emberclient.core.stats;

import java.util.ArrayDeque;
import java.util.Deque;

/** Rolling one-second click counter for local input statistics. */
public final class ClickRateCounter {
    private static final long WINDOW_MILLIS = 1_000L;
    private final Deque<Long> timestamps = new ArrayDeque<>();

    public synchronized void recordClick(long timestampMillis) {
        prune(timestampMillis);
        if (!timestamps.isEmpty() && timestampMillis < timestamps.peekLast()) {
            return;
        }
        timestamps.addLast(timestampMillis);
    }

    public synchronized int clicksPerSecond(long nowMillis) {
        prune(nowMillis);
        return timestamps.size();
    }

    public synchronized void reset() {
        timestamps.clear();
    }

    private void prune(long nowMillis) {
        long cutoff = nowMillis - WINDOW_MILLIS;
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.removeFirst();
        }
    }
}
