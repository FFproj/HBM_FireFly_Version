package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code BlockVent} / {@code BlockClorineSeal}: redstone-powered emitters. The old mod spawned
 * dedicated FX entities for the drifting clouds; the port reuses the gas block for chlorine and
 * vanilla particles for the decorative clouds.
 */
public class VentBlock extends Block {

    public enum Kind { CHLORINE, CLOUD, PINK, SEAL }

    private final Kind kind;

    public VentBlock(Kind kind) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL));
        this.kind = kind;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Feature gate (分析/1030): stop emitting (no gas blocks or cloud particles).
        if (!FeatureConfig.gasHazardsEnabled()) return;
        if (!level.hasNeighborSignal(pos)) return;
        emit(level, pos, random);
        level.scheduleTick(pos, this, 2);
    }

    private void emit(ServerLevel level, BlockPos pos, RandomSource random) {
        switch (kind) {
            case CHLORINE -> {
                BlockPos target = nearby(pos, random, 1.5D);
                if (level.getBlockState(target).isAir()) {
                    level.setBlockAndUpdate(target,
                        ModBlocks.GAS_BLOCKS.get("chlorine_gas").get().defaultBlockState());
                }
            }
            case CLOUD -> level.sendParticles(ParticleTypes.CLOUD,
                pos.getX() + 0.5D + random.nextGaussian() * 1.75D,
                pos.getY() + 0.5D + random.nextGaussian() * 1.75D,
                pos.getZ() + 0.5D + random.nextGaussian() * 1.75D,
                3, 0.1D, 0.1D, 0.1D, 0.01D);
            case PINK -> level.sendParticles(ParticleTypes.DRAGON_BREATH,
                pos.getX() + 0.5D + random.nextGaussian() * 2.0D,
                pos.getY() + 0.5D + random.nextGaussian() * 2.0D,
                pos.getZ() + 0.5D + random.nextGaussian() * 2.0D,
                3, 0.1D, 0.1D, 0.1D, 0.01D);
            case SEAL -> {
                Block gas = ModBlocks.GAS_BLOCKS.get("chlorine_gas").get();
                BlockPos current = pos;
                for (int i = 0; i < 50; i++) {
                    BlockState state = level.getBlockState(current);
                    if (state.isAir() || state.canBeReplaced()) {
                        level.setBlockAndUpdate(current, gas.defaultBlockState());
                    } else if (!state.is(gas) && !state.is(this)) {
                        break;
                    }
                    Direction dir = Direction.values()[random.nextInt(6)];
                    current = current.relative(dir);
                }
            }
        }
    }

    private static BlockPos nearby(BlockPos pos, RandomSource random, double scale) {
        return pos.offset((int) (random.nextGaussian() * scale),
            (int) (random.nextGaussian() * scale),
            (int) (random.nextGaussian() * scale));
    }
}
