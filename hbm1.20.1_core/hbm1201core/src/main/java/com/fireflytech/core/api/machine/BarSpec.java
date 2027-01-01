package com.fireflytech.core.api.machine;

/** One energy/progress bar in a declarative GUI (分析/241 §3.4). */
public record BarSpec(int x, int y, int width, int height, BarDirection direction) {

    public static BarSpec of(int x, int y, int width, int height, BarDirection direction) {
        return new BarSpec(x, y, width, height, direction);
    }

    public static BarSpec up(int x, int y, int width, int height) {
        return new BarSpec(x, y, width, height, BarDirection.UP);
    }

    public static BarSpec left(int x, int y, int width, int height) {
        return new BarSpec(x, y, width, height, BarDirection.LEFT);
    }
}
