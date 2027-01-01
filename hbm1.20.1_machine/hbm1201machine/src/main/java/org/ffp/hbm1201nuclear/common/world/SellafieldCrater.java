package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

/**
 * Community edition {@code com.hbm.world.Sellafield}: the sellafite crater generator used by
 * {@code /hbm gen sellafield} (radius 10-24, or 50 at a 1/50 roll; depth = radius * 0.35).
 *
 * <p>Walks a disc over the surface, digs a parabola-shaped pit
 * ({@code depth * (1 - (r/radius)^2)} deep) and lines the top three blocks of every column with
 * a ring of sellafite: {@code sellafield_4} at the centre out to {@code _0} and finally
 * {@code sellafield_slaked} at the rim, with one {@code sellafield_core} block at the centre.
 * The old generator ignored the Y of its origin and used the terrain height, which this port
 * keeps.</p>
 */
public final class SellafieldCrater {

    private SellafieldCrater() {}

    public static void generate(ServerLevel level, BlockPos center, int radius, int depth) {
        if (radius <= 0 || depth <= 0) return;

        int iRad = radius;
        for (int a = -iRad - 5; a <= iRad + 5; a++) {
            for (int b = -iRad - 5; b <= iRad + 5; b++) {
                double distance = Math.sqrt((double) a * a + (double) b * b);
                if (distance - level.random.nextInt(3) > radius) continue;

                int dep = (int) depthFunc(distance, radius, depth);
                int x = center.getX() + a;
                int z = center.getZ() + b;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;

                dig(level, x, z, top, dep);

                double ring = radius / 6.0D;
                BlockState fill;
                if (distance + level.random.nextInt(3) <= ring) {
                    fill = state(ModBlocks.SELLAFIELD_4);
                } else if (distance - level.random.nextInt(3) <= ring * 2.0D) {
                    fill = state(ModBlocks.SELLAFIELD_3);
                } else if (distance - level.random.nextInt(3) <= ring * 3.0D) {
                    fill = state(ModBlocks.SELLAFIELD_2);
                } else if (distance - level.random.nextInt(3) <= ring * 4.0D) {
                    fill = state(ModBlocks.SELLAFIELD_1);
                } else if (distance - level.random.nextInt(3) <= ring * 5.0D) {
                    fill = state(ModBlocks.SELLAFIELD_0);
                } else {
                    fill = state(ModBlocks.SELLAFIELD_SLAKED);
                }
                place(level, x, z, top, 3, fill);
            }
        }

        int coreY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, center.getX(), center.getZ()) - 1;
        level.setBlock(new BlockPos(center.getX(), coreY, center.getZ()),
            state(ModBlocks.SELLAFIELD_CORE), 2);
    }

    /** Old {@code depthFunc}: {@code -x^2 / rad^2 * depth + depth}. */
    private static double depthFunc(double distance, double radius, double depth) {
        return -distance * distance / (radius * radius) * depth + depth;
    }

    private static void dig(ServerLevel level, int x, int z, int top, int dep) {
        if (top < dep * 2) return;
        for (int i = 0; i < dep; i++) {
            int y = top - i;
            if (level.isOutsideBuildHeight(y)) break;
            level.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR
                .defaultBlockState(), 2);
        }
    }

    private static void place(ServerLevel level, int x, int z, int top, int depth, BlockState fill) {
        for (int i = 0; i < depth; i++) {
            int y = top - i;
            if (level.isOutsideBuildHeight(y)) break;
            level.setBlock(new BlockPos(x, y, z), fill, 2);
        }
    }

    private static BlockState state(java.util.function.Supplier<Block> block) {
        return block.get().defaultBlockState();
    }
}
