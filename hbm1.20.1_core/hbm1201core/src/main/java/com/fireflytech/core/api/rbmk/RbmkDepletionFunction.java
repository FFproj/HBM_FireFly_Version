package com.fireflytech.core.api.rbmk;

/**
 * Reactivity modifier as a function of remaining enrichment (0..1). Mirrors the old
 * {@code ItemRBMKRod.EnumDepleteFunc}; used by breeding fuels whose reactivity rises as the rod
 * burns down.
 */
public enum RbmkDepletionFunction {
    /** {@code enrichment} */
    LINEAR {
        @Override public double modifier(double enrichment) {
            return enrichment;
        }
    },
    /** {@code x + sin(x*pi)/2} — breeding fuels, peak around 28% depletion. */
    RAISING_SLOPE {
        @Override public double modifier(double enrichment) {
            return enrichment + Math.sin(enrichment * Math.PI) / 2.0D;
        }
    },
    /** {@code x + sin((x-1)^2*pi)} — strong breeders such as Th232, peak around 64%. */
    BOOSTED_SLOPE {
        @Override public double modifier(double enrichment) {
            return enrichment + Math.sin((enrichment - 1.0D) * (enrichment - 1.0D) * Math.PI);
        }
    },
    /** {@code x + sin(x*pi)/3} — the default for most fuels. */
    GENTLE_SLOPE {
        @Override public double modifier(double enrichment) {
            return enrichment + Math.sin(enrichment * Math.PI) / 3.0D;
        }
    },
    /** Always 1 — arcade-style neutron sources. */
    STATIC {
        @Override public double modifier(double enrichment) {
            return 1.0D;
        }
    };

    /** @param enrichment remaining enrichment in {@code [0, 1]} */
    public abstract double modifier(double enrichment);
}
