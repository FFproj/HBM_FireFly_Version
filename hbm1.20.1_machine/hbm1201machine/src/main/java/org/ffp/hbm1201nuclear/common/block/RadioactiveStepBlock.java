package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code BlockOre#onEntityWalking} radiation branch: walking on the block re-applies a
 * radiation potion. Only the ported blocks that used it are trinitite:
 * {@code waste_trinitite} / {@code waste_trinitite_red} apply level II for 5 s.
 */
public class RadioactiveStepBlock extends Block {

    private final int ticks;
    private final int level;

    public RadioactiveStepBlock(BlockBehaviour.Properties properties, int ticks, int level) {
        super(properties);
        this.ticks = ticks;
        this.level = level;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            // Old onEntityWalking applied the potion regardless of immunity/creative; the potion
            // path then decides what becomes dose and what only feeds the environment buffer.
            ModEffects.giveRadiation(living, this.ticks, this.level);
        }
        super.stepOn(level, pos, state, entity);
    }
}
