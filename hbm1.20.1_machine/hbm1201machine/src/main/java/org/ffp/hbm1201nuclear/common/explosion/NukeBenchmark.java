package org.ffp.hbm1201nuclear.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import org.ffp.hbm1201machine.Hbm1201machine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.explosion.RayMode;
import com.fireflytech.core.common.explosion.ScheduledNukeExplosion;

/**
 * Debug benchmark for the crater algorithms.
 *
 * <p>Builds the same stone platform before every run, then detonates a bare crater spec
 * (no fire, radiation, damage or cloud) through {@link ScheduledNukeExplosion} with an explicit
 * {@link RayMode}. The command is intentionally blocking; keep the radius small
 * (the debug command caps it at 120) because the server thread ticks the blast in a loop.</p>
 */
public final class NukeBenchmark {

    private static final BlockPos CENTER = new BlockPos(512, 200, 512);

    /** Platform thickness; the blast centre sits one block above its top. */
    private static final int PLATFORM_DEPTH = 9;

    private NukeBenchmark() {}

    public static String run(ServerLevel level, int radius) {
        StringBuilder summary = new StringBuilder("[bench] R=" + radius);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (RayMode mode : new RayMode[]{
            RayMode.BATCHED,
            RayMode.PARALLEL,
            RayMode.COLUMN,
            RayMode.SNAPSHOT}) {
            long buildStart = System.nanoTime();
            buildPlatform(level, radius, cursor);
            long buildMs = (System.nanoTime() - buildStart) / 1_000_000L;

            ExplosionSpec spec = ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(radius)
                .crater(true)
                .fire(false)
                .radiation(0.0F)
                .entityDamage(0.0D)
                .spawnCloud(false)
                .build();

            ScheduledNukeExplosion blast = ScheduledNukeExplosion.create(
                CENTER, spec, 7_000L + mode.ordinal(), false, mode);
            blast.start(level);

            long start = System.nanoTime();
            int ticks = 0;
            boolean done = false;
            while (ticks < 20_000) {
                if (blast.tick(level)) {
                    done = true;
                    break;
                }
                ticks++;
                try {
                    // Let the parallel worker pool run instead of starving it on the server thread.
                    Thread.sleep(1L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            long wallMs = (System.nanoTime() - start) / 1_000_000L;
            if (!done) blast.cancel(level);
            blast.finish(level);

            String line = "[bench] R=" + radius + " mode=" + mode
                + " build=" + buildMs + "ms wall=" + wallMs + "ms ticks=" + ticks
                + " blocks=" + blast.blocksRemoved() + " reads=" + blast.blockReads()
                + (done ? "" : " TIMEOUT");
            Hbm1201machine.LOGGER.info(line);
            summary.append('\n').append(line);
        }
        return summary.toString();
    }

    private static void buildPlatform(ServerLevel level, int radius,
                                      BlockPos.MutableBlockPos cursor) {
        int half = radius + 4;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                for (int dy = -PLATFORM_DEPTH; dy <= -1; dy++) {
                    cursor.set(CENTER.getX() + dx, CENTER.getY() + dy, CENTER.getZ() + dz);
                    level.setBlock(cursor, Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
    }
}
