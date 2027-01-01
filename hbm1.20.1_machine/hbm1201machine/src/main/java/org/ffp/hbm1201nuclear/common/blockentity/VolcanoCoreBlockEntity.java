package org.ffp.hbm1201nuclear.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201nuclear.common.block.VolcanoCoreBlock;
import org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity;
import org.ffp.hbm1201nuclear.common.init.ModBlockEntities;

/**
 * Old {@code BlockVolcano.TileEntityVolcanoCore}.
 *
 * <p>Every ten ticks the active core blasts a magma channel, raises the magma level, spews
 * volcanic fragments, smokes and surrounds itself with lava. Growing variants raise a new core
 * one block higher on a slow timer; extinguishing variants finally flood themselves with lava.
 * The old custom volcanic/radioactive lava blocks are not ported, so vanilla lava stands in.</p>
 */
public class VolcanoCoreBlockEntity extends BlockEntity {

    private int volcanoTimer;

    public VolcanoCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VOLCANO_CORE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state,
                            VolcanoCoreBlockEntity core) {
        if (level.isClientSide || !(level instanceof ServerLevel server)) return;
        if (!(state.getBlock() instanceof VolcanoCoreBlock block)) return;

        core.volcanoTimer++;
        if (core.volcanoTimer % 10 == 0) {
            if (!block.isSmoldering()) {
                core.blastMagmaChannel(server, pos);
                core.raiseMagma(server, pos);
            } else {
                core.blastMagmaChamber(server, pos, 15.0D);
                core.meltSurface(server, pos, 50, 50.0D, 10.0D);
            }
            core.surroundLava(level, pos);
            if (!block.isSmoldering()) {
                core.spawnBlobs(server, pos);
                server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D,
                    pos.getY() + 10.5D, pos.getZ() + 0.5D, 8, 1.0D, 1.0D, 1.0D, 0.02D);
            }
        }

        if (core.volcanoTimer >= getUpdateRate(block)) {
            core.volcanoTimer = 0;
            if (block.isGrowing() && pos.getY() < 200) {
                level.setBlock(pos.above(), state, 3);
                level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2);
                return;
            }
            if (block.isExtinguishing()) {
                level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2);
            }
        }
        core.setChanged();
    }

    private static int getUpdateRate(VolcanoCoreBlock block) {
        if (block.variant() == VolcanoCoreBlock.Variant.STATIC_EXTINGUISHING) {
            return 60 * 60 * 20;
        }
        if (block.isGrowing()) {
            return 60 * 60 * 20 / 250;
        }
        return 10;
    }

    /** Two lava blasts: one upward channel and one from the bedrock to the core. */
    private void blastMagmaChannel(ServerLevel level, BlockPos pos) {
        lavaBlast(level, pos.offset(0, level.random.nextInt(15) + 1, 0), 7);
        lavaBlast(level, pos.offset((int) (level.random.nextGaussian() * 3),
            -pos.getY() + level.random.nextInt(pos.getY() + 1),
            (int) (level.random.nextGaussian() * 3)), 10);
    }

    private void blastMagmaChamber(ServerLevel level, BlockPos pos, double size) {
        for (int i = 0; i < 2; i++) {
            double distance = size / (i + 1);
            lavaBlast(level, pos.offset(
                (int) (level.random.nextGaussian() * distance),
                (int) (level.random.nextGaussian() * distance),
                (int) (level.random.nextGaussian() * distance)), 7);
        }
    }

    private static void lavaBlast(ServerLevel level, BlockPos center, int radius) {
        int r2 = radius * radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx < radius; dx++) {
            for (int dy = -radius; dy < radius; dy++) {
                for (int dz = -radius; dz < radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz >= r2) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.isOutsideBuildHeight(cursor) || !level.hasChunkAt(cursor)) {
                        continue;
                    }
                    BlockState target = level.getBlockState(cursor);
                    if (target.isAir()) continue;
                    if (target.getDestroySpeed(level, cursor) < 0.0F) continue;
                    level.setBlock(cursor, Blocks.LAVA.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Random surface melting: solid blocks become lava, soft ones disappear. */
    private void meltSurface(ServerLevel level, BlockPos pos, int count, double radius,
                             double depth) {
        for (int i = 0; i < count; i++) {
            int x = (int) Math.floor(pos.getX() + level.random.nextGaussian() * radius);
            int z = (int) Math.floor(pos.getZ() + level.random.nextGaussian() * radius);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1
                - (int) Math.floor(Math.abs(level.random.nextGaussian() * depth));
            BlockPos target = new BlockPos(x, y, z);
            if (level.isOutsideBuildHeight(target) || !level.hasChunkAt(target)) continue;
            BlockState state = level.getBlockState(target);
            if (state.isAir()) continue;
            if (state.getDestroySpeed(level, target) >= 50.0F) continue;
            level.setBlock(target, state.isSolidRender(level, target)
                ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private void raiseMagma(ServerLevel level, BlockPos pos) {
        int x = pos.getX() - 10 + level.random.nextInt(21);
        int y = pos.getY() + level.random.nextInt(11);
        int z = pos.getZ() - 10 + level.random.nextInt(21);
        BlockPos target = new BlockPos(x, y, z);
        if (!level.hasChunkAt(target)) return;
        if (level.getBlockState(target).isAir()
            && level.getBlockState(target.below()).is(Blocks.LAVA)) {
            level.setBlock(target, Blocks.LAVA.defaultBlockState(), 2);
        }
    }

    private void surroundLava(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    level.setBlock(pos.offset(dx, dy, dz), Blocks.LAVA.defaultBlockState(), 2);
                }
            }
        }
    }

    private void spawnBlobs(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 3; i++) {
            ShrapnelEntity.spawn(level, pos.getX() + 0.5D, pos.getY() + 1.5D,
                pos.getZ() + 0.5D,
                level.random.nextGaussian() * 0.2D, 1.0D + level.random.nextDouble(),
                level.random.nextGaussian() * 0.2D, true, true);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("timer", volcanoTimer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        volcanoTimer = tag.getInt("timer");
    }
}
