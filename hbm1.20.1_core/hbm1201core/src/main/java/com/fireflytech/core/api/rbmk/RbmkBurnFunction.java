package com.fireflytech.core.api.rbmk;

/**
 * Reactivity-versus-flux curves from the old {@code ItemRBMKRod.EnumBurnFunc}. The formulas are
 * kept identical to the 1.7.10 mod so existing fuel stats keep their behaviour.
 *
 * <p>{@code flux} is the incoming flux already multiplied by the enrichment modifier, and
 * {@code reactivity} is the fuel's base reactivity.</p>
 */
public enum RbmkBurnFunction {
    /** Constant self-rate, no dependence on flux. */
    PASSIVE {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return selfRate;
        }
    },
    LOG_TEN {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return Math.log10(flux + 1.0D) * 0.5D * reactivity;
        }
    },
    PLATEU {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return (1.0D - Math.exp(-flux / 25.0D)) * reactivity;
        }
    },
    ARCH {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return Math.max((flux - (flux * flux / 10_000.0D)) / 100.0D * reactivity, 0.0D);
        }
    },
    SIGMOID {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return reactivity / (1.0D + Math.exp(-(flux - 50.0D) / 10.0D));
        }
    },
    SQUARE_ROOT {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return Math.sqrt(flux) * reactivity / 10.0D;
        }
    },
    LINEAR {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return flux / 100.0D * reactivity;
        }
    },
    QUADRATIC {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return flux * flux / 10_000.0D * reactivity;
        }
    },
    EXPERIMENTAL {
        @Override public double reactivity(double flux, double selfRate, double reactivity) {
            return flux * (Math.sin(flux) + 1.0D) * reactivity;
        }
    };

    /**
     * @param flux       incoming flux after the enrichment modifier
     * @param selfRate   the fuel's self-ignition rate (PASSIVE only)
     * @param reactivity the fuel's base reactivity
     * @return reactivity contribution in the old arbitrary unit
     */
    public abstract double reactivity(double flux, double selfRate, double reactivity);
}
