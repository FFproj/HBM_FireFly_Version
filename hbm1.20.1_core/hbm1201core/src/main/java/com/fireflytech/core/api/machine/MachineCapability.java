package com.fireflytech.core.api.machine;

/**
 * The three Forge capability kinds a machine face can expose (分析/243). Used by
 * {@link MachineFaceSpec} so one rule set can describe items, fluids and energy independently.
 */
public enum MachineCapability {
    ITEM,
    FLUID,
    ENERGY
}
