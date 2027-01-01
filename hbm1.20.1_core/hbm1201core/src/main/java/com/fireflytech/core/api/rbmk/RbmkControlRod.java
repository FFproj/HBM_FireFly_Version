package com.fireflytech.core.api.rbmk;

/**
 * A control rod column. {@code insertion} is 0 (fully withdrawn) to 1 (fully inserted); the
 * reactor manager applies the resulting absorption. Automatic rods additionally expose a
 * {@link RbmkControlLogic} selected by the block entity.
 */
public interface RbmkControlRod extends RbmkColumn {

    @Override
    default RbmkColumnKind kind() {
        return RbmkColumnKind.CONTROL;
    }

    /** Current insertion, 0..1. */
    double insertion();

    /** Sets insertion, clamped to 0..1. */
    void setInsertion(double value);

    /** Target insertion used by automatic logic. */
    default double target() {
        return insertion();
    }

    /** Sets the target; the rod moves towards it at {@link #speed()} per tick. */
    default void setTarget(double value) {
        setInsertion(value);
    }

    /** Maximum insertion change per tick, 0..1. */
    default double speed() {
        return 0.01D;
    }

    /**
     * Whether the rod may move this tick. ReaSim control rods return false without a charged
     * energy buffer; every other rod is always powered.
     */
    default boolean hasPower() {
        return true;
    }

    /** Absorption multiplier at full insertion. */
    default double absorption() {
        return 1.0D;
    }

    /**
     * Old {@code TileEntityRBMKControlManual#getMult} surge: a transient positive reactivity
     * contribution while a rod is being inserted. It peaks near 90% insertion and is zero when
     * withdrawing. The value is added to the extracted-neutron fraction before clamping.
     */
    default double surge() {
        return 0.0D;
    }

    /** Optional automatic logic; null for a manual rod. */
    default RbmkControlLogic logic() {
        return null;
    }
}
