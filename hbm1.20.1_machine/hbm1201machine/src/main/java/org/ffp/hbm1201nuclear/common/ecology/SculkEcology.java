package org.ffp.hbm1201nuclear.common.ecology;

import com.fireflytech.core.api.radiation.RadiationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal sculk ecosystem: irradiated sculk absorbs a little chunk radiation and slowly
 * converts adjacent natural stone into more irradiated sculk. Budgeted; no vanilla sculk
 * spreader dependency.
 */
public final class SculkEcology {

    public static final double SPREAD_FIELD = 10.0D;
    private static final int MAX_SAMPLES = 64;

    private SculkEcology() {}

    /** Absorb a small fraction of the chunk field; returns the sculk block count used. */
    public static int absorb(ServerLevel level, ChunkPos chunk) {
        double field = RadiationSystem.field(level, chunk);
        if (field <= 0.0D) return 0;
        int count = findSculk(level, chunk, MAX_SAMPLES).size();
        if (count == 0) return 0;
        double reduction = Math.min(field * 0.05D, count * 0.02D);
        if (reduction > 0.0D) {
            RadiationSystem.setField(level, chunk, Math.max(0.0D, field - reduction));
        }
        return count;
    }

    /** Convert up to {@code budget} adjacent natural stone blocks into irradiated sculk. */
    public static int spread(ServerLevel level, ChunkPos chunk, int budget, boolean force) {
        if (RadiationSystem.field(level, chunk) < SPREAD_FIELD) return 0;
        List<BlockPos> sources = findSculk(level, chunk, MAX_SAMPLES);
        if (sources.isEmpty()) return 0;

        int changed = 0;
        for (BlockPos source : sources) {
            if (changed >= budget) break;
            Direction direction = force
                ? firstSpreadDirection(level, source)
                : Direction.values()[level.random.nextInt(6)];
            if (direction == null) continue;
            BlockPos target = source.relative(direction);
            BlockState state = level.getBlockState(target);
            if (!isSpreadTarget(state)) continue;
            if (!force && level.random.nextInt(4) != 0) continue;
            level.setBlock(target, ModBlocks.IRRADIATED_SCULK.get().defaultBlockState(), 2);
            changed++;
        }
        return changed;
    }

    private static List<BlockPos> findSculk(ServerLevel level, ChunkPos chunkPos, int limit) {
        List<BlockPos> found = new ArrayList<>();
        if (!level.isLoaded(new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ()))) {
            return found;
        }
        LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
        int minY = level.getMinBuildHeight();
        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.maybeHas(SculkEcology::isSculk)) continue;
            int baseY = minY + (index << 4);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        if (isSculk(section.getBlockState(x, y, z))) {
                            found.add(new BlockPos(chunkPos.getMinBlockX() + x,
                                baseY + y, chunkPos.getMinBlockZ() + z));
                            if (found.size() >= limit) return found;
                        }
                    }
                }
            }
        }
        return found;
    }

    private static Direction firstSpreadDirection(ServerLevel level, BlockPos source) {
        for (Direction direction : Direction.values()) {
            if (isSpreadTarget(level.getBlockState(source.relative(direction)))) {
                return direction;
            }
        }
        return null;
    }

    private static boolean isSculk(BlockState state) {
        return state.is(ModBlocks.IRRADIATED_SCULK.get())
            || state.is(ModBlocks.IRRADIATED_SCULK_CATALYST.get());
    }

    private static boolean isSpreadTarget(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)
            || state.is(Blocks.TUFF) || state.is(Blocks.CALCITE)
            || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE)
            || state.is(Blocks.GRANITE) || state.is(Blocks.BLACKSTONE);
    }
}
