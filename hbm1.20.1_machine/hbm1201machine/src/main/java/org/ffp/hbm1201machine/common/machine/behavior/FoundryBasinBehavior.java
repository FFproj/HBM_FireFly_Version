package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.material.MaterialStack;

/** Foundry basin (old {@code TileEntityFoundryBasin}): large molds only, pour from above. */
public final class FoundryBasinBehavior extends FoundryCastingBehavior {

    public static final String MACHINE = "foundry_basin";

    @Override
    public boolean largeMold() {
        return true;
    }

    @Override
    public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return false;
    }

    @Override
    public MaterialStack flow(Level level, BlockPos pos, Direction side, MaterialStack stack) {
        return stack;
    }
}
