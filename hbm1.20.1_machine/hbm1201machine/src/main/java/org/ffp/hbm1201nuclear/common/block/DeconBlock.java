package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.ffp.hbm1201nuclear.common.blockentity.DeconBlockEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code BlockDecon}: the player decontaminator. A metal casing that clears the radiation
 * dose of any living entity standing in the two-block box above/around it.
 */
public class DeconBlock extends BaseEntityBlock {

    public DeconBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeconBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide
            ? null
            : createTickerHelper(type, ModBlockEntities.DECON.get(), DeconBlockEntity::tick);
    }

    /** Old {@code townaura} effect: a few rising motes above the casing. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        double x = pos.getX() + 0.125D + random.nextDouble() * 0.75D;
        double y = pos.getY() + 1.1D;
        double z = pos.getZ() + 0.125D + random.nextDouble() * 0.75D;
        level.addParticle(ParticleTypes.MYCELIUM, x, y, z, 0.0D, 0.04D, 0.0D);
    }
}
