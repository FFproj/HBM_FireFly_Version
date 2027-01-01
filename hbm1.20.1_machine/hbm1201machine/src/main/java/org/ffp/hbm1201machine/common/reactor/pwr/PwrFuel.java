package org.ffp.hbm1201machine.common.reactor.pwr;

/**
 * Old {@code ItemPWRFuel.EnumPWRFuel}: the fifteen PWR fuel types, in the old ordinal order.
 * {@code heatEmission} is TU per flux; the reaction function maps flux-per-rod to flux output;
 * {@code yield} is the total flux needed to deplete one rod.
 */
public enum PwrFuel {

    MEU("meu", 5.0D, Function.LOG, 600.0D, 2_500.0D, 1_000_000_000D),
    HEU233("heu233", 7.5D, Function.SQRT, 25.0D, 1.0D, 1_000_000_000D),
    HEU235("heu235", 7.5D, Function.SQRT, 22.5D, 1.0D, 1_000_000_000D),
    MEN("men", 7.5D, Function.LOG, 675.0D, 2_500.0D, 1_000_000_000D),
    HEN237("hen237", 7.5D, Function.SQRT, 27.5D, 1.0D, 1_000_000_000D),
    MOX("mox", 7.5D, Function.LOG, 600.0D, 2_500.0D, 1_000_000_000D),
    MEP("mep", 7.5D, Function.LOG, 675.0D, 2_500.0D, 1_000_000_000D),
    HEP239("hep239", 10.0D, Function.SQRT, 22.5D, 1.0D, 1_000_000_000D),
    HEP241("hep241", 10.0D, Function.SQRT, 25.0D, 1.0D, 1_000_000_000D),
    MEA("mea", 7.5D, Function.LOG, 750.0D, 2_500.0D, 1_000_000_000D),
    HEA242("hea242", 10.0D, Function.SQRT, 25.0D, 1.0D, 1_000_000_000D),
    HES326("hes326", 12.5D, Function.SQRT, 27.5D, 1.0D, 1_000_000_000D),
    HES327("hes327", 12.5D, Function.SQRT, 30.0D, 1.0D, 1_000_000_000D),
    BFB_AM_MIX("bfb_am_mix", 2.5D, Function.SQRT, 15.0D, 1.0D, 250_000_000D),
    BFB_PU241("bfb_pu241", 2.5D, Function.SQRT, 15.0D, 1.0D, 250_000_000D);

    public enum Function {
        /** {@code log10(x / div + 1) * level}. */
        LOG,
        /** Old {@code FunctionSqrt}: {@code squirt(x) * level}. */
        SQRT
    }

    private final String id;
    private final double heatEmission;
    private final Function function;
    private final double level;
    private final double div;
    private final double yield;

    PwrFuel(String id, double heatEmission, Function function, double level, double div,
            double yield) {
        this.id = id;
        this.heatEmission = heatEmission;
        this.function = function;
        this.level = level;
        this.div = div;
        this.yield = yield;
    }

    public String id() {
        return id;
    }

    public double heatEmission() {
        return heatEmission;
    }

    public double yield() {
        return yield;
    }

    public double output(double fluxPerRod) {
        double x = fluxPerRod / div;
        if (function == Function.LOG) {
            x += 1.0D;
            if (x <= 0.0D) return 0.0D;
            return Math.log10(x) * level;
        }
        return squirt(x) * level;
    }

    /** Old {@code BobMathUtil.squirt}: a sqrt shifted so it stays finite below zero. */
    private static double squirt(double x) {
        double shifted = x + 2.0D;
        return Math.sqrt(x + 1.0D / (shifted * shifted)) - 1.0D / shifted;
    }

    public static PwrFuel byId(String id) {
        for (PwrFuel fuel : values()) {
            if (fuel.id.equals(id)) return fuel;
        }
        return null;
    }
}
