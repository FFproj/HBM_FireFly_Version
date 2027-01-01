package com.fireflytech.core.api.rbmk;

/**
 * Per-column render state for block entity renderers. Kept small and primitive so it can be
 * packed into a client sync packet once per snapshot interval.
 */
public record RbmkColumnRenderState(
    int rodColor,
    double insertion,
    double heat,
    boolean hasLid,
    boolean running,
    double steam
) {

    public static final RbmkColumnRenderState IDLE =
        new RbmkColumnRenderState(0xFFFFFF, 0.0D, 0.0D, false, false, 0.0D);

    public RbmkColumnRenderState {
        rodColor &= 0xFFFFFF;
        insertion = clamp01(insertion);
        if (!Double.isFinite(heat) || heat < 0.0D) heat = 0.0D;
        if (!Double.isFinite(steam) || steam < 0.0D) steam = 0.0D;
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
