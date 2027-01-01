package com.fireflytech.core.common.util;

/**
 * Formatting helpers for the look-overlay status lines (分析/232, moved to core in 分析/242).
 * One consistent grammar: {@code §7Label: §fValue} for state lines and
 * {@link #progress(String, long, long)} for a coloured block bar plus percent.
 */
public final class StatusLines {

    /** Default bar width in unifont cells; the overlay panel sizes itself from the text. */
    public static final int BAR_SEGMENTS = 20;

    private StatusLines() {
    }

    /** {@code ████████░░░░} — green fill, dark empty. */
    public static String bar(long value, long max) {
        return bar(value, max, BAR_SEGMENTS);
    }

    public static String bar(long value, long max, int segments) {
        int width = Math.max(1, segments);
        long clamped = Math.max(0L, max <= 0 ? 0L : Math.min(value, max));
        int filled = max <= 0 ? 0 : (int) Math.round((double) clamped / max * width);
        filled = Math.max(0, Math.min(width, filled));
        return "§a" + "█".repeat(filled) + "§8" + "░".repeat(width - filled);
    }

    /** {@code §7Progress: ████████░░░░ §f40%}. */
    public static String progress(String label, long value, long max) {
        long pct = max <= 0 ? 0 : Math.round(100.0D * Math.max(0L, Math.min(value, max)) / max);
        return "§7" + label + ": " + bar(value, max) + " §f" + pct + "%";
    }
}
