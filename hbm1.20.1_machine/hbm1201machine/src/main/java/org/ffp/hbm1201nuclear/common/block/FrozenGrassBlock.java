package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Old {@code WasteEarth} frozen branch: walking applies slowness III for two minutes
 * (old {@code moveSlowdown}, 2 * 60 * 20 ticks, amplifier 2). Drops a snowball.
 */
public class FrozenGrassBlock extends Block {

    public FrozenGrassBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                2 * 60 * 20, 2));
        }
        super.stepOn(level, pos, state, entity);
    }
}
