package com.fireflytech.core.api.fluid;

/**
 * Fluid transport tiers. The old mod's integer "pressure" (0..5) is deliberately downgraded to a
 * throughput tier: a pipe/tank of tier N can move at most {@link #transferPerTick(int)} mB per
 * tick. Recipes that used to require a pressure now require a minimum tier (see 分析/10 §2).
 */
public final class FluidTier {

    public static final int MAX = 5;

    private FluidTier() {}

    public static int clamp(int tier) {
        return Math.max(0, Math.min(MAX, tier));
    }

    /** mB/t carried by a tier-0..5 pipe/tank. */
    public static int transferPerTick(int tier) {
        return switch (clamp(tier)) {
            case 0 -> 500;
            case 1 -> 2_000;
            case 2 -> 8_000;
            case 3 -> 32_000;
            case 4 -> 128_000;
            default -> 512_000;
        };
    }

    /** Old pressure 0..5 -> tier 0..5 (kept as the migration rule for recipes). */
    public static int fromPressure(int pressure) {
        return clamp(pressure);
    }
}
