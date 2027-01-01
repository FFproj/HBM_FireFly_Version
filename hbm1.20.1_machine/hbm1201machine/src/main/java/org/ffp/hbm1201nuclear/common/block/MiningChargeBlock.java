package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Old {@code DetMiner}: a mining charge.
 *
 * <p>Radius-4 blast, every destroyed block drops (old {@code ExAttrib.ALLDROP}) and nothing takes
 * damage (old {@code ExAttrib.NOHURT}). Unbreakable blocks are left alone. The old "destroyed by
 * another explosion re-primes itself" rule is not ported, like the other charge blocks.</p>
 */
public class MiningChargeBlock extends Block implements IBomb {

    private static final int RADIUS = 4;

    public MiningChargeBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(0.1F, 0.0F)
            .sound(SoundType.METAL)
            .noLootTable());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        explode(level, pos);
    }

    /** Old {@code DetMiner.onBlockDestroyedByExplosion}: chain into a fresh charge. */
    @Override
    @SuppressWarnings("deprecation")
    public void wasExploded(Level level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        if (level instanceof ServerLevel server) {
            org.ffp.hbm1201nuclear.common.bomb.MultiBombScheduler.after(server, 1,
                () -> explode(server, pos));
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        if (!(level instanceof ServerLevel server)) return BombReturnCode.DETONATED;

        int r2 = RADIUS * RADIUS;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -RADIUS; dx < RADIUS; dx++) {
            for (int dy = -RADIUS; dy < RADIUS; dy++) {
                for (int dz = -RADIUS; dz < RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz >= r2) continue;
                    cursor.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!server.hasChunkAt(cursor)) continue;
                    BlockState state = server.getBlockState(cursor);
                    if (state.isAir()) continue;
                    if (state.getDestroySpeed(server, cursor) < 0.0F) continue;
                    BlockEntity be = server.getBlockEntity(cursor);
                    Block.dropResources(state, server, cursor, be, null, ItemStack.EMPTY);
                    server.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        server.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            2.0F, 1.2F);
        server.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 4, 0.6D, 0.6D, 0.6D, 0.0D);
        return BombReturnCode.DETONATED;
    }
}
