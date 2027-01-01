package com.fireflytech.core.api.machine;

/**
 * Item that exposes a legacy {@link MachineToolType}. Machine blocks check this interface before
 * falling through to the normal menu/placement path, so a tool click never opens a GUI by accident.
 */
public interface MachineTool {

    MachineToolType machineToolType();
}
