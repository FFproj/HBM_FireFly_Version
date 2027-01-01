package com.fireflytech.core.api.material;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A block that can receive molten material, ported from {@code api.hbm.block.ICrucibleAcceptor}.
 * Blocks implement this directly (foundry channel/tank/outlet/basin/mold) or delegate to their
 * block entity.
 *
 * <p>Pours come from above (the crucible stream); flows come sideways from a channel/tank.
 * Implementations must return the leftover material ({@code null} = everything accepted).
 */
public interface ICrucibleAcceptor {

    boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                                 Direction side, MaterialStack stack);

    /** Adds what fits and returns the leftover, or {@code null} when fully accepted. */
    MaterialStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ,
                       Direction side, MaterialStack stack);

    boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack);

    /** Adds what fits and returns the leftover, or {@code null} when fully accepted. */
    MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack);
}
