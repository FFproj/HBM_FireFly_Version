package com.fireflytech.core.api.machine;

import org.jetbrains.annotations.Nullable;

/**
 * Live values shown by a declarative GUI (分析/241 §3.4). Implemented by processing behaviours;
 * other behaviours can implement it to expose progress without the base class.
 */
public interface MachineGuiStateSource {

    /** Progress in ticks. */
    int guiProgress();

    /** Duration of the current operation in ticks; <= 0 means "no progress bar". */
    int guiDuration(MachineHost host);

    /** Structured status shown in the GUI, or null. */
    @Nullable
    default MachineStatusLine guiStatus(MachineHost host) {
        return null;
    }
}
