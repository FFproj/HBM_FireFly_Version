package org.ffp.hbm1201machine.common.block;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Old {@code RBMKDebris} family: the melted RBMK column remains. BURNING emits flames, RADIATING
 * also pulses radiation, and DIGAMMA turns adjacent pribris/corium into digamma debris.
 */
public class PribrisBlock extends Block {

    public enum Kind {
        BLANK,
        BURNING,
        RADIATING,
        DIGAMMA
    }

    private final Kind kind;

    public PribrisBlock(Kind kind) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(50.0F, 600.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .randomTicks());
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                        BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!level.isClientSide && kind != Kind.BLANK) {
            level.scheduleTick(pos, this, nextDelay(level.random));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        switch (kind) {
            case BURNING -> burningTick(level, pos, random);
            case RADIATING -> {
                burningTick(level, pos, random);
                RadiationSystem.pulseArea(level, pos, 5.0D, 4.0D);
            }
            case DIGAMMA -> {
                convertNeighbours(level, pos);
                level.scheduleTick(pos, this, 20);
            }
            default -> {
            }
        }
    }

    private void burningTick(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            level.sendParticles(ParticleTypes.FLAME,
                pos.getX() + 0.25D + random.nextDouble() * 0.5D, pos.getY() + 1.75D,
                pos.getZ() + 0.25D + random.nextDouble() * 0.5D,
                1, 0.0D, 0.05D, 0.0D, 0.01D);
            level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                1.0F, 0.3F + random.nextFloat() * 0.7F);
        }
        // Old fire spread into the air and was smothered by foam / boron / water.
        if (random.nextInt(10) == 0) {
            Direction dir = Direction.values()[random.nextInt(6)];
            BlockPos next = pos.relative(dir);
            if (level.getBlockState(next).isAir()) {
                level.setBlockAndUpdate(next,
                    org.ffp.hbm1201machine.common.init.ModBlocks.MELTDOWN_GAS.get()
                        .defaultBlockState());
            }
        }
        int extinguish = smotherChance(level, pos);
        if (extinguish > 0 && random.nextInt(extinguish) == 0) {
            level.setBlockAndUpdate(pos,
                org.ffp.hbm1201machine.common.init.ModBlocks.PRIBRIS.get()
                    .defaultBlockState());
            return;
        }
        level.scheduleTick(pos, this, nextDelay(random));
    }

    private static int smotherChance(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(side));
            String path = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getKey(state.getBlock()).getPath();
            if (state.is(net.minecraft.world.level.block.Blocks.WATER)
                || state.is(net.minecraft.world.level.block.Blocks.SAND)
                || path.contains("foam") || path.contains("boron")) {
                return 10;
            }
        }
        return 0;
    }

    private void convertNeighbours(ServerLevel level, BlockPos pos) {
        Block self = this;
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            BlockState state = level.getBlockState(next);
            String path = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getKey(state.getBlock()).getPath();
            if (state.getBlock() instanceof PribrisBlock other && other != self) {
                level.setBlockAndUpdate(next, defaultBlockState());
            } else if (path.equals("block_corium") || path.equals("block_corium_cobble")) {
                level.setBlockAndUpdate(next, defaultBlockState());
            }
        }
    }

    private static int nextDelay(RandomSource random) {
        return 100 + random.nextInt(20);
    }
}
