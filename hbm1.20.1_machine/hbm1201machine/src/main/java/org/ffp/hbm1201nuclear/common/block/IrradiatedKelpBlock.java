package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.KelpBlock;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Radioactive kelp head. Reuses vanilla {@link KelpBlock}'s growth/waterlogged behaviour, but
 * grows our body block instead of {@code minecraft:kelp_plant}.
 */
public class IrradiatedKelpBlock extends KelpBlock {

    public IrradiatedKelpBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected Block getBodyBlock() {
        return ModBlocks.IRRADIATED_KELP_PLANT.get();
    }
}
