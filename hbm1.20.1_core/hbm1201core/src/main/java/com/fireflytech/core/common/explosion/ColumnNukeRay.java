package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.common.config.Config;

/**
 * EXPERIMENTAL crater collector: a ring-ordered vertical column carve.
 *
 * <p>This is the counterpart to the ray collectors, built for the algorithm comparison in
 * {@code 分析/411}. It walks the old {@code ExplosionBalefire} square spiral (one column per
 * step), but each column carves a vertical slice of the blast sphere instead of a Balefire
 * shaft:</p>
 *
 * <pre>
 * half = sqrt(R² - x² - z²)
 * for y in [centreY - half, centreY + half]:
 *     resistance budget -= pow(resistance, 7.5 - fac)   // fac from |y - centreY| / R
 *     remove the block while the budget lasts
 * </pre>
 *
 * <p>The result is ball/bowl shaped, starts destroying on the first tick and touches each
 * removed block roughly once. It is <b>not</b> meant to reproduce the MK5 ray crater exactly;
 * it exists to measure the output-sensitive alternative. The per-column budget is the same
 * {@code strength = 2R} as one old ray, so obsidian/bedrock still stop a column early.</p>
 */
final class ColumnNukeRay extends NukeRay {

    private final ServerLevel level;
    private final int posX;
    private final int posY;
    private final int posZ;
    private final int radius;
    private final int strength;
    private final int nlimit;
    private final int radiusSq;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    /** Old {@code ExplosionBalefire} spiral state. */
    private int n = 1;
    private int lastposX;
    private int lastposZ;

    private int columnsProcessed;
    private int blocksRemoved;
    private long blockReads;
    private long collectNanos;
    private int collectTicks;
    private long maxTickNanos;
    private boolean complete;

    ColumnNukeRay(ServerLevel level, int x, int y, int z, int strength, int radius) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.strength = strength;
        this.radius = radius;
        this.radiusSq = radius * radius;
        this.nlimit = radiusSq * 4;
    }

    @Override
    void collectTick(int maxRays) {
        if (complete) return;
        long start = System.nanoTime();
        long deadline = start + Config.explosionMsPerTick * 1_000_000L;
        int limit = Math.max(1, maxRays);
        int processed = 0;

        while (!complete && processed < limit && System.nanoTime() < deadline) {
            breakColumn(lastposX, lastposZ);
            advanceSpiral();
            processed++;
            columnsProcessed++;
            if (n > nlimit) complete = true;
        }

        long elapsed = System.nanoTime() - start;
        collectNanos += elapsed;
        collectTicks++;
        if (elapsed > maxTickNanos) maxTickNanos = elapsed;
    }

    /** Old {@code ExplosionBalefire.update}: process the current square-spiral cell, then advance. */
    private void advanceSpiral() {
        int shell = (int) Math.floor((Math.sqrt(n) + 1.0D) / 2.0D);
        int shell2 = shell * 2;
        if (shell2 == 0) {
            n = nlimit + 1;
            return;
        }
        int leg = (int) Math.floor((n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        int element = (n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        lastposX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        lastposZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        n++;
    }

    private void breakColumn(int x, int z) {
        int distanceSq = x * x + z * z;
        if (distanceSq > radiusSq) return;

        int half = (int) Math.sqrt(radiusSq - distanceSq);
        int top = posY + half;
        int bottom = posY - half;
        int worldX = posX + x;
        int worldZ = posZ + z;

        // Do not read the empty sky above the terrain: one heightmap lookup per column instead
        // of dozens of air getBlockState calls. Floating blocks above the surface are outside
        // this experimental crater model (the ray collectors still handle them).
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, worldX, worldZ) - 1;
        int start = Math.min(posY, surface);
        int visibleTop = Math.min(top, surface);

        float res = strength;
        for (int y = start; y >= bottom && res > 0.0F; y--) {
            res = carve(worldX, y, worldZ, res);
        }
        for (int y = start + 1; y <= visibleTop && res > 0.0F; y++) {
            res = carve(worldX, y, worldZ, res);
        }
    }

    /** @return the remaining per-column resistance budget; {@code <= 0} stops the column. */
    private float carve(int x, int y, int z, float res) {
        cursor.set(x, y, z);
        BlockState state = level.getBlockState(cursor);
        blockReads++;
        if (state.isAir()) return res;

        if (!(state.getBlock() instanceof LiquidBlock)) {
            // Same exponent shape as one old ray: cheap near the centre, expensive at the rim.
            double fac = (1.0D - Math.min(1.0D, Math.abs(y - posY) / (double) radius)) * 7.0D;
            res -= (float) Math.pow(resistance(state), 7.5D - fac);
            if (res <= 0.0F) return res;
        }

        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
        blocksRemoved++;
        return res;
    }

    private float resistance(BlockState state) {
        if (state.is(Blocks.SANDSTONE)) return 6.0F;
        if (state.is(Blocks.OBSIDIAN)) return 18.0F;
        return state.getExplosionResistance(level, cursor, null);
    }

    @Override
    void destroyTick(long deadlineNanos) {
        // The column collector does its work in collectTick; no separate destruction phase.
    }

    @Override
    boolean isComplete() {
        return complete;
    }

    @Override
    void cancel() {
        complete = true;
    }

    @Override
    int raysCollected() {
        return columnsProcessed;
    }

    @Override
    int raysTotal() {
        return nlimit;
    }

    @Override
    int chunksProcessed() {
        return 0;
    }

    @Override
    int blocksRemoved() {
        return blocksRemoved;
    }

    @Override
    int collectTicks() {
        return collectTicks;
    }

    @Override
    long collectNanos() {
        return collectNanos;
    }

    @Override
    int destroyTicks() {
        return 0;
    }

    @Override
    long destroyNanos() {
        return 0L;
    }

    @Override
    long maxDestroyTickNanos() {
        return maxTickNanos;
    }

    @Override
    long snapshotNanos() {
        return 0L;
    }

    @Override
    long traceNanos() {
        return 0L;
    }

    @Override
    long blockReads() {
        return blockReads;
    }
}
