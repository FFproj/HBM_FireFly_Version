package com.fireflytech.core.api.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/**
 * Content hook for the pollution system: lets a module add effects on top of the fixed
 * diffusion/destruction passes without replacing the storage.
 *
 * <p>Registered once during setup; the default installation registers none. The hooks are only
 * invoked while the corresponding list is non-empty, so an addon-free game pays nothing.</p>
 */
public interface PollutionEffect {

    /**
     * Called after a diffusion pass rewrites a cell.
     *
     * @param values the cell's four channel values, indexed by {@link PollutionType#ordinal()}
     */
    default void onSpread(ServerLevel level, int cellX, int cellZ, float[] values) {
    }

    /** Called before the default destruction pass removes/replaces a block. */
    default void onDestroy(ServerLevel level, BlockPos pos, PollutionType type, float value) {
    }

    /** Called after the default hostile-mob soot buff has been applied. */
    default void onMobSpawn(Mob mob, float soot) {
    }
}
