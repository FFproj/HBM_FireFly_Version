package com.fireflytech.core.api.machine;

import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidSideMode;

/**
 * Per-face I/O mode used by {@link MachineFaceConfig} (分析/243 P2b). The meaning of IN/OUT
 * depends on the capability:
 *
 * <ul>
 *   <li>FLUID: fill / drain;</li>
 *   <li>ITEM: insert / extract;</li>
 *   <li>ENERGY: receive / extract.</li>
 * </ul>
 *
 * {@link #NONE} means the face exposes no capability at all, so pipes/cables do not attach.
 */
public enum MachineIoMode {
    NONE,
    IN,
    OUT,
    BOTH;

    public boolean allowsIn() {
        return this == IN || this == BOTH;
    }

    public boolean allowsOut() {
        return this == OUT || this == BOTH;
    }

    public FluidSideMode asFluidSideMode() {
        return switch (this) {
            case NONE -> FluidSideMode.NONE;
            case IN -> FluidSideMode.INPUT;
            case OUT -> FluidSideMode.OUTPUT;
            case BOTH -> FluidSideMode.BOTH;
        };
    }

    public static MachineIoMode fromFluidSideMode(FluidSideMode mode) {
        return switch (mode) {
            case NONE -> NONE;
            case INPUT -> IN;
            case OUTPUT -> OUT;
            case BOTH -> BOTH;
        };
    }

    /**
     * Network role implied by this mode (分析/243 P2b-3). Keeps the per-face configuration and the
     * fluid network/overlay/panel on the same answer; {@link #NONE} maps to
     * {@link FluidPortRole#UNSPECIFIED}, which the machine port layer treats as "off".
     */
    public FluidPortRole asFluidPortRole() {
        return switch (this) {
            case NONE -> FluidPortRole.UNSPECIFIED;
            case IN -> FluidPortRole.INPUT;
            case OUT -> FluidPortRole.OUTPUT;
            case BOTH -> FluidPortRole.BOTH;
        };
    }
}
