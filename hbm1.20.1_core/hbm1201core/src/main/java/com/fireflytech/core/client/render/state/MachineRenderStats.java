package com.fireflytech.core.client.render.state;

/**
 * Lightweight BER counters for R2.2 performance baselines and devmonitor sampling.
 * Cumulative by default; call {@link #resetCounters()} before a measurement window.
 */
public final class MachineRenderStats {

    private static long berRenders;
    private static long groupsRendered;
    private static long totalBerNanos;
    private static long maxBerNanos;

    private MachineRenderStats() {}

    public static void recordBer(long nanos) {
        berRenders++;
        totalBerNanos += Math.max(0L, nanos);
        if (nanos > maxBerNanos) maxBerNanos = nanos;
    }

    public static void recordGroup() {
        groupsRendered++;
    }

    public static long berRenders() { return berRenders; }
    public static long groupsRendered() { return groupsRendered; }
    public static long totalBerNanos() { return totalBerNanos; }
    public static long maxBerNanos() { return maxBerNanos; }
    public static double averageBerMillis() {
        return berRenders == 0 ? 0.0D : totalBerNanos / 1_000_000.0D / berRenders;
    }

    public static void resetCounters() {
        berRenders = 0;
        groupsRendered = 0;
        totalBerNanos = 0;
        maxBerNanos = 0;
    }
}
