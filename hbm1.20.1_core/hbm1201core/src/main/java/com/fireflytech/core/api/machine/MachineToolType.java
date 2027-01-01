package com.fireflytech.core.api.machine;

/**
 * Legacy tool categories that may act on a machine (old {@code api.hbm.block.IToolable.ToolType}).
 *
 * <p>Only the three tools ported in the stage-1 batch are listed; the old DEFUSER/TORCH/BOLT
 * categories had no ported consumers and can be appended when they gain one.
 */
public enum MachineToolType {
    /** Old {@code wrench}: pipe anchor linking, no per-block tool action. */
    WRENCH,
    /** Old {@code screwdriver}: cycles settings, removes molds/filters. */
    SCREWDRIVER,
    /** Old {@code hand_drill}: like the screwdriver, plus filter inversion on the foundry outlet. */
    HAND_DRILL
}
