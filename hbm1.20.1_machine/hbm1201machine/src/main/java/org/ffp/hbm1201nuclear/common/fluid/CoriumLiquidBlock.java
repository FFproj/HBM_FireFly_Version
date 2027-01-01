package org.ffp.hbm1201nuclear.common.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

import java.util.function.Supplier;

/**
 * Old {@code CoriumFinite}: corium slowly solidifies into {@code block_corium} (source) or
 * {@code block_corium_cobble} (flowing), burns and contaminates anything inside it.
 */
public class CoriumLiquidBlock extends LiquidBlock {

    public CoriumLiquidBlock(Supplier<? extends FlowingFluid> fluid,
                             Properties properties) {
        super(fluid, properties);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos,
                           RandomSource random) {
        if (random.nextInt(10) != 0) return;
        Block target = state.getFluidState().isSource()
            ? ModBlocks.BLOCK_CORIUM.get()
            : ModBlocks.BLOCK_CORIUM_COBBLE.get();
        level.setBlockAndUpdate(pos, target.defaultBlockState());
    }

    @Override
    public void entityInside(BlockState state, net.minecraft.world.level.Level level,
                             BlockPos pos, Entity entity) {
        entity.setSecondsOnFire(3);
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            ModEffects.giveRadiation(living, 5 * 20, 4);
            living.hurt(level.damageSources().magic(), 2.0F);
        }
    }
}
