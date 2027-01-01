package com.fireflytech.core.api.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * One column of an RBMK reactor. A column is usually a block entity, but the simulation only
 * sees this interface so it can also be driven from tests or synthetic reactors.
 *
 * <p><b>Ownership.</b> The reactor manager owns the tick order and the flux/heat bookkeeping.
 * A column only exposes its role, its efficiencies and its per-tick hook. It must never run its
 * own reactor simulation.</p>
 *
 * <p><b>Threading.</b> All methods are called on the server thread, in deterministic x/z/y order,
 * except {@link #saveState}/{@link #loadState} which run during chunk save/load.</p>
 */
public interface RbmkColumn {

    /** Absolute position of this column. */
    BlockPos pos();

    /** Role in the reactor graph. */
    RbmkColumnKind kind();

    // --- flux -------------------------------------------------------------------------------

    /** Whether the column wants {@link #receiveFlux(RbmkFlux)} calls. */
    default boolean isFluxReceiver() {
        return false;
    }

    /**
     * Whether the column can accept a stream <em>right now</em>. Dynamic counterpart of
     * {@link #isFluxReceiver()}: an outgasser with no valid input must let the stream pass
     * through instead of swallowing it. Defaults to the static receiver flag.
     */
    default boolean canReceiveFluxNow() {
        return isFluxReceiver();
    }

    /** Called once per reactor tick with the flux that reached this column. */
    default void receiveFlux(RbmkFlux flux) {
    }

    /** Flux currently stored/received, for gauges and snapshots. */
    default RbmkFlux receivedFlux() {
        return RbmkFlux.ZERO;
    }

    /**
     * Clears the per-tick flux buffer. The manager calls this after fuel rods have burned and
     * before the new streams are propagated, so a rod sees exactly one tick of incoming flux.
     */
    default void clearFlux() {
    }

    /** Flux this column emits per tick (fuel rods, neutron sources). */
    default RbmkFlux emitFlux() {
        return RbmkFlux.ZERO;
    }

    // --- moderation / reflection / absorption ------------------------------------------------

    /** 0..1; fraction of fast flux converted to thermal when passing through. */
    default double moderatorEfficiency() {
        return 0.0D;
    }

    /**
     * Whether the column carries graphite inside itself (old {@code RBMKRod#moderated} and
     * {@code RBMKControl#moderated}). A self-moderated column slows the stream exactly like a
     * graphite column in the same position before it absorbs or receives it.
     */
    default boolean selfModerated() {
        return false;
    }

    /**
     * Whether this column uses the old ReaSim diffusion model: fuel rods emit eight streams at
     * 0.75x flux with {@code reaSimRange}, and control rods of this type need energy to move.
     */
    default boolean reaSim() {
        return false;
    }

    /** 0..1; fraction of flux reflected back towards the source. */
    default double reflectorEfficiency() {
        return 0.0D;
    }

    /** 0..1; fraction of flux absorbed (and optionally converted to heat). */
    default double absorberEfficiency() {
        return 0.0D;
    }

    /**
     * Fraction of absorbed flux turned into heat instead of simply disappearing
     * (old {@code dialAbsorberHeatConversion}).
     */
    default double absorberHeatConversion() {
        return 0.05D;
    }

    // --- heat ---------------------------------------------------------------------------------

    /** Adds heat (TU-like unit), clamped by the implementation. */
    default void addHeat(double heat) {
    }

    /** Current heat. */
    default double heat() {
        return 0.0D;
    }

    /** Heat at which the column melts/damages itself; 0 means unlimited. */
    default double maxHeat() {
        return 0.0D;
    }

    /** Removes up to {@code heat}; returns the amount actually removed. */
    default double removeHeat(double heat) {
        return 0.0D;
    }

    // --- safety / rendering -------------------------------------------------------------------

    /** Whether the column has a lid; uncovered columns leak radiation. */
    default boolean hasLid() {
        return false;
    }

    /** 0xRRGGBB tint used by fuel rod and console rendering. */
    default int rodColor() {
        return 0xFFFFFF;
    }

    /** Called after the meltdown event was not cancelled, for every column of the reactor. */
    default void onMeltdown(RbmkMeltdownContext context) {
    }

    // --- lifecycle ----------------------------------------------------------------------------

    /**
     * Per-tick extension point, called in deterministic order. Use it for column-local work that
     * does not need to know the full flux graph (inventory, timers, client sync flags).
     */
    default void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
    }

    /** Writes column-owned state. The manager never inspects the tag. */
    default void saveState(CompoundTag tag) {
    }

    /** Reads state written by {@link #saveState(CompoundTag)}. */
    default void loadState(CompoundTag tag) {
    }
}
