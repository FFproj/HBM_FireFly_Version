package org.ffp.hbm1201machine.common.block;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code BlockGasMeltdown}: an invisible, replaceable meltdown cloud that spreads to air,
 * irradiates its cell and slowly dissipates.
 */
public class MeltdownGasBlock extends Block {

    public MeltdownGasBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE)
            .noCollission()
            .noOcclusion()
            .replaceable()
            .instabreak()
            .sound(SoundType.SNOW)
            .randomTicks());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        RadiationSystem.pulseArea(level, pos, 1.0D, 3.0D);
        level.sendParticles(ParticleTypes.CLOUD,
            pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
            pos.getZ() + random.nextDouble(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        if (random.nextInt(350) == 0) {
            level.removeBlock(pos, false);
            return;
        }
        Direction dir = Direction.values()[random.nextInt(6)];
        BlockPos next = pos.relative(dir);
        if (level.getBlockState(next).isAir()) {
            level.setBlockAndUpdate(next, ModBlocks.MELTDOWN_GAS.get().defaultBlockState());
        }
    }
}
