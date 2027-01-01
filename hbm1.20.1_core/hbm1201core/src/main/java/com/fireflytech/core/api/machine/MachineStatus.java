package com.fireflytech.core.api.machine;

import java.util.Locale;

/**
 * Shared machine status vocabulary (分析/242 §1.1, 分析/241 §3.7). GUI status lines, the look
 * overlay, comparators and logging all report the same states instead of each behaviour inventing
 * its own strings.
 */
public enum MachineStatus {
    IDLE,
    WORKING,
    PAUSED,
    NO_ENERGY,
    NO_INPUT,
    NO_OUTPUT_SPACE,
    NO_FLUID,
    ERROR;

    /** Translation key used by the default status text. */
    public String translationKey() {
        return "fireflytechcore.status." + name().toLowerCase(Locale.ROOT);
    }
}
