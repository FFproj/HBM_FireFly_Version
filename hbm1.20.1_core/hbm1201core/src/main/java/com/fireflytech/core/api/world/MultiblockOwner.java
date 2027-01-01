package com.fireflytech.core.api.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Marker interface for the master block of a player-assembled multiblock machine. A
 * {@code MachinePartBlock} that is broken while formed calls {@link #onPartBroken} so the
 * master can deform the rest of the structure (removing the other parts and dropping the
 * machine).
 */
public interface MultiblockOwner {

    /** Called by a formed part block when the player breaks it. */
    default void onPartBroken(Level level, BlockPos masterPos, BlockPos partPos) {}
}
