package com.fireflytech.core.api.rbmk;

import net.minecraft.resources.ResourceLocation;

/**
 * Immutable fuel statistics shared by every rod of the same fuel type. Registered through
 * {@link RbmkFuels}; content modules normally load them from
 * {@code data/<namespace>/rbmk/fuels/<id>.json} (R1) or build them in code.
 *
 * <p>Field meanings match the old {@code ItemRBMKRod}:</p>
 * <ul>
 *   <li>{@code totalYield} — total incoming flux the rod can absorb before depletion
 *       (named to avoid the restricted Java identifier {@code yield});</li>
 *   <li>{@code reactivity} / {@code selfRate} — burn-curve parameters;</li>
 *   <li>{@code xenonGen} / {@code xenonBurn} — poison production and burn-up;</li>
 *   <li>{@code heatPerFlux} — heat per out-flux;</li>
 *   <li>{@code diffusion} — core-to-hull heat transfer rate;</li>
 *   <li>{@code meltingPoint} — hull temperature at which the rod melts;</li>
 *   <li>{@code splitsWith} / {@code splitsInto} — incoming and released neutron classes;</li>
 *   <li>{@code color} — 0xRRGGBB rod tint;</li>
 *   <li>{@code heatCoeffStart} / {@code heatCoeffLength} — optional heat-coefficient window.</li>
 * </ul>
 */
public record RbmkFuelDefinition(
    ResourceLocation id,
    double totalYield,
    double reactivity,
    double selfRate,
    RbmkBurnFunction burnFunction,
    RbmkDepletionFunction depletionFunction,
    double xenonGen,
    double xenonBurn,
    double heatPerFlux,
    double diffusion,
    double meltingPoint,
    RbmkNeutronType splitsWith,
    RbmkNeutronType splitsInto,
    int color,
    double heatCoeffStart,
    double heatCoeffLength
) {

    public RbmkFuelDefinition {
        if (id == null) throw new IllegalArgumentException("RBMK fuel id must not be null");
        if (burnFunction == null) burnFunction = RbmkBurnFunction.LOG_TEN;
        if (depletionFunction == null) depletionFunction = RbmkDepletionFunction.GENTLE_SLOPE;
        if (splitsWith == null) splitsWith = RbmkNeutronType.SLOW;
        if (splitsInto == null) splitsInto = RbmkNeutronType.FAST;
        color &= 0xFFFFFF;

        totalYield = Math.max(0.0D, totalYield);
        reactivity = Math.max(0.0D, reactivity);
        selfRate = Math.max(0.0D, selfRate);
        xenonGen = Math.max(0.0D, xenonGen);
        xenonBurn = Math.max(0.0D, xenonBurn);
        heatPerFlux = Math.max(0.0D, heatPerFlux);
        diffusion = Math.max(0.0D, diffusion);
        meltingPoint = Math.max(1.0D, meltingPoint);
        heatCoeffLength = Math.max(0.0D, heatCoeffLength);
    }

    /** Convenience constructor with the old defaults for the less-used fields. */
    public static RbmkFuelDefinition basic(ResourceLocation id, double totalYield,
                                           double reactivity, double heatPerFlux, int color) {
        return new RbmkFuelDefinition(id, totalYield, reactivity, 0.0D,
            RbmkBurnFunction.LOG_TEN, RbmkDepletionFunction.GENTLE_SLOPE,
            0.5D, 50.0D, heatPerFlux, 0.02D, 1_000.0D,
            RbmkNeutronType.SLOW, RbmkNeutronType.FAST, color, 0.0D, 0.0D);
    }

    /** Reactivity before xenon, using the old burn curve and depletion modifier. */
    public double reactivity(double incomingFlux, double enrichment) {
        double modified = incomingFlux * depletionFunction.modifier(enrichment);
        return burnFunction.reactivity(modified, selfRate, reactivity);
    }
}
