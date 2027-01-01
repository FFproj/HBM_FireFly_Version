package com.fireflytech.core.api.rbmk;

/**
 * A fuel channel column. Extends {@link RbmkColumn} so a fuel block entity can implement a single
 * interface; {@link #kind()} defaults to {@link RbmkColumnKind#FUEL}.
 *
 * <p>The reactor manager calls {@link #burn(double)} with the incoming thermal flux and expects
 * the out-flux plus side effects (depletion, xenon, core/hull heat). The rod owns its own burn
 * state; the manager never writes the fuel's NBT directly.</p>
 */
public interface RbmkFuelRod extends RbmkColumn {

    /** Fuel definition of the inserted rod, or null when the channel is empty. */
    @org.jetbrains.annotations.Nullable
    RbmkFuelDefinition fuel();

    /** Whether a fuel rod is currently inserted. */
    default boolean hasFuel() {
        return fuel() != null;
    }

    @Override
    default RbmkColumnKind kind() {
        return RbmkColumnKind.FUEL;
    }

    /** Remaining lifetime, in the same unit as {@link RbmkFuelDefinition#totalYield()}. */
    double remainingYield();

    /** Remaining enrichment in {@code [0, 1]}; drives the depletion modifier. */
    default double enrichment() {
        double max = fuel().totalYield();
        return max <= 0.0D ? 0.0D
            : Math.max(0.0D, Math.min(1.0D, remainingYield() / max));
    }

    /** Xenon poison in the old 0..100 scale. */
    default double poison() {
        return 0.0D;
    }

    /** Fuel centre temperature; may exceed the melting point without immediate failure. */
    default double coreHeat() {
        return 0.0D;
    }

    /** Hull temperature; compared against {@link RbmkFuelDefinition#meltingPoint()}. */
    default double hullHeat() {
        return 0.0D;
    }

    /**
     * Burns the rod for one reactor tick.
     *
     * @param inFlux incoming thermal flux
     * @return out-flux released into the reactor graph (before column/stream handling)
     */
    default double burn(double inFlux) {
        return 0.0D;
    }

    /**
     * Moves heat from the fuel core to the hull once per tick (old {@code updateHeat}).
     *
     * @param diffusionMod global {@code fuelDiffusionMod} rule
     */
    default void updateHeat(double diffusionMod) {
    }

    /**
     * Allows the rod to take heat from its column (old heat provision / diffusion).
     *
     * @param columnHeat heat currently stored in the column
     * @return heat moved into the fuel, in the reactor's heat unit
     */
    default double provideHeat(double columnHeat) {
        return 0.0D;
    }

    @Override
    default int rodColor() {
        return fuel().color();
    }
}
