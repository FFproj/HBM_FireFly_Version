package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import com.fireflytech.core.api.explosion.BlastMaterials;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.common.config.Config;

/**
 * Old {@code ExplosionBalefire}: the Balefire bomb's terrain engine, now used by <b>every</b>
 * nuclear blast (the user's "ring scheme").
 *
 * <p>Not a ray crater. A square spiral cursor walks every (x,z) inside the radius ring by ring;
 * for each column it starts at the surface height and digs straight down, with a depth that
 * shrinks with the distance from the centre plus a sine jitter, so the result is a field of
 * uneven shafts and an overall sunken surface instead of a bowl.</p>
 *
 * <p>Faithful details kept from 1.7.10:</p>
 * <ul>
 *   <li>{@code maxdepth = 10 + radius * 0.25} (R=250 → 72 blocks);</li>
 *   <li>{@code depth = maxdepth * dist / radius + sin(dist * 0.15 + 2) * 2};</li>
 *   <li>1/10 chance of a flame at the shaft floor: the green {@code balefire} block for the
 *       Balefire bomb, vanilla fire for every other warhead;</li>
 *   <li>the last 5 blocks of the shaft convert stone to {@code sellafield_slaked};</li>
 *   <li>a schrabidium cluster stops the column and (1/10) turns into a euphemium cluster with
 *       balefire above it.</li>
 * </ul>
 *
 * <p>Pacing copies {@code EntityBalefire}: one tick does {@code speed} columns and {@code speed}
 * grows by one every tick. The port additionally caps each tick at {@code nuke.msPerTick}, so a
 * full Tsar (R=500, ~785k columns, ~40M block writes) takes longer than the old entity but cannot
 * freeze the server. There is no resistance budget and no impact of block hardness — the old
 * engine ignored both.</p>
 *
 * <p>No entity damage here — the scheduler's per-tick {@code dealDamage(2R)} is identical to the
 * old entity.</p>
 */
final class BalefireColumnRay extends NukeRay {

    /** Ticks the cursor may wait for a chunk before forcing a synchronous load. */
    private static final int STALL_TICKS_FORCE_LOAD = 40;

    private final ServerLevel level;
    private final int posX;
    private final int posY;
    private final int posZ;
    private final int radius;
    /** Old {@code maxdepth = 10 + radius * 0.25}. */
    private final int maxDepth;
    private final int nlimit;
    private final int minBuildHeight;
    /** True = the green balefire block (real Balefire bomb); false = vanilla fire (Little Boy). */
    private final boolean greenFlame;
    /** Content-supplied flame/slag/cluster blocks; the core default is fire and nothing else. */
    private final BlastMaterials materials;
    /** The detonation, for block-level immunity/conversion hooks. */
    private final ExplosionSpec spec;

    private int n = 1;
    private int shell;
    private int leg;
    private int element;
    private int lastX;
    private int lastZ;
    private int speed = 1;
    private boolean done;
    /** Set when the cursor is waiting for its chunk (region tickets load it async). */
    private boolean stalled;
    private int stallTicks;
    private int stallChunkX = Integer.MIN_VALUE;
    private int stallChunkZ = Integer.MIN_VALUE;

    // diagnostics
    private int columns;
    private int blocksRemoved;
    private int blocksPlaced;
    private int collectTicks;
    private long collectNanos;

    BalefireColumnRay(ServerLevel level, int x, int y, int z, int radius, boolean greenFlame,
                      ExplosionSpec spec) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.radius = radius;
        this.maxDepth = spec.craterDepth() > 0.0F
            ? (int) spec.craterDepth()
            : (int) (10 + radius * 0.25D);
        this.nlimit = radius * radius * 4;
        this.minBuildHeight = level.getMinBuildHeight();
        this.greenFlame = greenFlame;
        this.materials = ExplosionEngine.materials();
        this.spec = spec;
    }

    /** Old {@code EntityBalefire#onUpdate}: {@code speed += 1; for (i < speed) update();}. */
    @Override
    void collectTick(int ignored) {
        if (done) return;
        long start = System.nanoTime();
        long deadline = start + Config.explosionMsPerTick * 1_000_000L;
        stalled = false;
        speed++;
        for (int i = 0; i < speed; i++) {
            if (update()) {
                done = true;
                break;
            }
            if (stalled) break;
            // The old entity had no budget and accelerated without limit; a full Tsar would do
            // ~1400 columns in its last tick (~190k block writes). Cap each tick like the other
            // crater engines so the server keeps its frame, at the cost of a few extra ticks.
            if (System.nanoTime() >= deadline) break;
        }
        collectTicks++;
        collectNanos += System.nanoTime() - start;
    }

    /** The columns are destroyed inside {@link #update()}; nothing is deferred. */
    @Override
    void destroyTick(long deadlineNanos) {
        // no-op
    }

    /** Old {@code ExplosionBalefire#update}. @return true when the spiral is exhausted. */
    private boolean update() {
        if (n == 0) return true;
        if (!columnChunkReady(lastX, lastZ)) {
            stalled = true;
            return false;
        }

        breakColumn(lastX, lastZ);

        shell = (int) Math.floor((Math.sqrt(n) + 1) / 2);
        int shell2 = shell * 2;
        if (shell2 == 0) return true;

        leg = (int) Math.floor((double) (n - (shell2 - 1) * (shell2 - 1)) / shell2);
        element = (n - (shell2 - 1) * (shell2 - 1)) - shell2 * leg - shell + 1;
        lastX = leg == 0 ? shell : leg == 1 ? -element : leg == 2 ? -shell : element;
        lastZ = leg == 0 ? element : leg == 1 ? shell : leg == 2 ? -element : -shell;
        n++;
        return n > nlimit;
    }

    /**
     * The spiral cursor waits at the first column whose chunk is not loaded yet. The scheduled
     * blast already added region tickets for the whole square, so the chunk streams in within a
     * few ticks; waiting keeps the crater complete and avoids a synchronous chunk load on the
     * server thread. After {@link #STALL_TICKS_FORCE_LOAD} ticks the chunk is force-loaded, the
     * same safety valve the sphere carve uses.
     */
    private boolean columnChunkReady(int x, int z) {
        int chunkX = (posX + x) >> 4;
        int chunkZ = (posZ + z) >> 4;
        if (level.isLoaded(new BlockPos(posX + x, posY, posZ + z))) {
            stallTicks = 0;
            return true;
        }
        if (chunkX != stallChunkX || chunkZ != stallChunkZ) {
            stallChunkX = chunkX;
            stallChunkZ = chunkZ;
            stallTicks = 0;
        }
        if (stallTicks++ >= STALL_TICKS_FORCE_LOAD) {
            level.getChunk(chunkX, chunkZ);
            stallTicks = 0;
        }
        return false;
    }

    /** Old {@code ExplosionBalefire#breakColumn}: dig one vertical shaft from the surface down. */
    private void breakColumn(int x, int z) {
        int dist = radius - (int) Math.sqrt(x * x + z * z);
        if (dist <= 0) return;

        int pX = posX + x;
        int pZ = posZ + z;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pX, pZ);
        int depth = (int) (maxDepth * dist / (double) radius + Math.sin(dist * 0.15D + 2) * 2);
        depth = Math.max(y - depth, minBuildHeight);
        columns++;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        while (y > depth) {
            cursor.set(pX, y, pZ);
            BlockState cluster = materials.convertCluster(level.getBlockState(cursor));
            if (cluster != null) {
                if (level.random.nextInt(10) == 0) {
                    place(pX, y + 1, pZ, flame());
                    place(pX, y, pZ, cluster);
                }
                return;
            }
            remove(cursor);
            y--;
        }

        if (level.random.nextInt(10) == 0) {
            place(pX, depth + 1, pZ, flame());
        }

        BlockState slag = materials.sellafield();
        if (slag != null) {
            for (int i = depth; i > depth - 5; i--) {
                cursor.set(pX, i, pZ);
                if (level.getBlockState(cursor).is(Blocks.STONE)) {
                    level.setBlock(cursor, slag, 2);
                    blocksPlaced++;
                }
            }
        }
    }

    /** Old placed its green balefire; the Little Boy reuse wants ordinary fire instead. */
    private BlockState flame() {
        return materials.flame(greenFlame);
    }

    private void remove(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        // Old DecoBlockAlt-style exemption and sellafield/waste-style conversion.
        if (state.getBlock() instanceof com.fireflytech.core.api.explosion.IBlastImmune immune
            && immune.immuneToBlast(level, pos, state, spec)) {
            return;
        }
        if (state.getBlock() instanceof com.fireflytech.core.api.explosion.IBlastConversion conversion) {
            BlockState result = conversion.blastResult(level, pos, state, spec);
            if (result != null) {
                level.setBlock(pos, result, 2);
                blocksPlaced++;
                return;
            }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        blocksRemoved++;
    }

    private void place(int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (level.isOutsideBuildHeight(pos)) return;
        level.setBlock(pos, state, 2);
        blocksPlaced++;
    }

    // --- NukeRay surface -------------------------------------------------------

    @Override
    boolean isComplete() {
        return done;
    }

    @Override
    void cancel() {
        done = true;
    }

    @Override
    int raysCollected() {
        return columns;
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
        return collectNanos / Math.max(1, collectTicks);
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
    public String traceStats() {
        return "columns=" + columns + " speed=" + speed + " maxDepth=" + maxDepth
            + " placed=" + blocksPlaced;
    }
}
