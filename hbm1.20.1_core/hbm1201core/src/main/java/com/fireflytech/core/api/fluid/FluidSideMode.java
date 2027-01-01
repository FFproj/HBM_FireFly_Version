package com.fireflytech.core.api.fluid;

/**
 * Per-face fluid access mode for machines, tanks and (later) pipes.
 * Mirrors the modern mod convention: each side is independently NONE/INPUT/OUTPUT/BOTH.
 */
public enum FluidSideMode {
    NONE,
    INPUT,
    OUTPUT,
    BOTH;

    public boolean canFill() {
        return this == INPUT || this == BOTH;
    }

    public boolean canDrain() {
        return this == OUTPUT || this == BOTH;
    }

    public FluidSideMode cycle() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Port role this face mode implies; {@link #NONE} disables the port (UNSPECIFIED). */
    public FluidPortRole asPortRole() {
        return switch (this) {
            case NONE -> FluidPortRole.UNSPECIFIED;
            case INPUT -> FluidPortRole.INPUT;
            case OUTPUT -> FluidPortRole.OUTPUT;
            case BOTH -> FluidPortRole.BOTH;
        };
    }
}
