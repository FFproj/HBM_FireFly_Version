package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Radioactive kelp body. Reuses vanilla {@link KelpPlantBlock}, but points its head lookup at
 * {@link ModBlocks#IRRADIATED_KELP}.
 */
public class IrradiatedKelpPlantBlock extends KelpPlantBlock {

    public IrradiatedKelpPlantBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return (GrowingPlantHeadBlock) ModBlocks.IRRADIATED_KELP.get();
    }
}
