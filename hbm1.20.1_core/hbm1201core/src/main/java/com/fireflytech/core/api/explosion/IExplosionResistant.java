package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets a block override how much of a blast it absorbs. Implemented by the block class; the
 * engine consults it before the vanilla explosion resistance, so concrete-lined reactor
 * containments and blast doors can survive a core meltdown.
 */
public interface IExplosionResistant {

    /**
     * @return effective blast resistance at this position; {@code 0} means "destroyed by anything",
     *         very large values survive every port blast
     */
    float blastResistance(Level level, BlockPos pos, BlockState state, ExplosionSpec spec);
}
