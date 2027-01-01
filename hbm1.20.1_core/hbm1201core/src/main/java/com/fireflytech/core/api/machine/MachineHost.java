package com.fireflytech.core.api.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Minimal view of a machine block entity exposed to {@link MachineBehavior}. Keeps the behavior
 * contract in core without importing a content module's concrete block entity.
 */
public interface MachineHost {

    BlockPos getBlockPos();

    Level getLevel();

    void setChanged();

    MachineDefinition definition();

    long getEnergyStoredLong();

    long getMaxEnergyStoredLong();

    /**
     * The per-instance behaviour, or {@code null} for passive machines. Custom menus/screens use it
     * to reach the same inventory/state the behaviour exposes.
     */
    @org.jetbrains.annotations.Nullable
    default MachineBehavior behavior() {
        return null;
    }

    /**
     * Consume FE from the machine's own buffer for a processing cost or internal transfer.
     * Unlike the Forge-facing {@code IEnergyStorage#extractEnergy}, this bypasses the external
     * extract limit ({@code maxExtract} is 0 for CONSUMER machines) and clamps at zero.
     */
    long extractEnergyLong(long amount);

    long receiveEnergyLong(long amount);

    /** Internal generation into a source buffer (bypasses the receiver limit; clamps to capacity). */
    long addEnergyLong(long amount);

    /**
     * Gate the external energy-net access (battery input/buffer/output/none modes). Internal
     * processing/item transfer is unaffected.
     */
    default void setEnergyAccess(boolean receive, boolean extract) {}

    /** Set the receiver priority used by the energy net (batteries expose this in their GUI). */
    default void setEnergyPriority(com.fireflytech.core.api.energy.EnergyPriority priority) {}

    /**
     * Runtime per-face configuration (分析/243 P2b), or {@code null} when this host has none.
     * Behaviours use it to keep their port roles/overlays consistent with the capability gating.
     */
    @org.jetbrains.annotations.Nullable
    default MachineFaceConfig faceConfig() {
        return null;
    }

    /**
     * Look-overlay status provider (分析/242 §1.1), or {@code null} when this machine has none.
     * The core overlay reads this from any master block entity, including addon machines.
     */
    @org.jetbrains.annotations.Nullable
    default StatusLineProvider statusProvider() {
        return null;
    }
}
