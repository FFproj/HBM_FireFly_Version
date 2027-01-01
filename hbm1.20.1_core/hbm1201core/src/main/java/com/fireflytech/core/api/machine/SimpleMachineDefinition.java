package com.fireflytech.core.api.machine;

/**
 * Ready-to-use immutable {@link MachineDefinition} for addons that do not need a custom record.
 */
public record SimpleMachineDefinition(String id, MachineRole role, long energyCapacity,
                                      long energyRate) implements MachineDefinition {

    @Override
    public boolean hasEnergy() {
        return role != MachineRole.PASSIVE;
    }
}
