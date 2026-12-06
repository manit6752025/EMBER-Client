package dev.emberclient.core.stats;

/** Thread-safe counters for local session HUDs and post-match summaries. */
public final class SessionStats {
    private long kills;
    private long deaths;
    private long wins;
    private long losses;

    public synchronized void recordKill() { kills++; }
    public synchronized void recordDeath() { deaths++; }
    public synchronized void recordWin() { wins++; }
    public synchronized void recordLoss() { losses++; }

    public synchronized Snapshot snapshot() {
        return new Snapshot(kills, deaths, wins, losses);
    }

    public record Snapshot(long kills, long deaths, long wins, long losses) {
        public double killDeathRatio() {
            if (deaths == 0) return kills;
            return (double) kills / deaths;
        }
    }
}
