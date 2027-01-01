package org.ffp.hbm1201resource.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Simplified old BlockGeysir: particle plume when the block above is air. */
public class GeysirBlock extends Block {

    private final boolean nether;

    public GeysirBlock(Properties properties, boolean nether) {
        super(properties);
        this.nether = nether;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir() || random.nextInt(8) != 0) return;
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.05D;
        double z = pos.getZ() + 0.5D;
        if (nether) {
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0D, 0.02D, 0.0D);
        } else {
            level.addParticle(ParticleTypes.CLOUD, x, y, z, 0.0D, 0.04D, 0.0D);
        }
    }
}
