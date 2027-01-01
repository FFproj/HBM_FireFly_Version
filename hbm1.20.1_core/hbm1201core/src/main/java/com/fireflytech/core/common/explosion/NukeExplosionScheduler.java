package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.api.explosion.BlastJob;
import com.fireflytech.core.api.explosion.BlastShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;

/**
 * Entry point for paced blasts: resolves the spec's shape, runs the pre-detonation callbacks,
 * creates the job and queues it in the level's saved data. The core server tick advances every
 * queued job.
 */
public final class NukeExplosionScheduler {

    private NukeExplosionScheduler() {}

    public static void schedule(ServerLevel level, BlockPos pos, ExplosionSpec spec) {
        schedule(level, pos, spec, ExplosionEngine.resolveShape(spec));
    }

    /**
     * Old {@code EntityBalefire}: the column/ring scheduler with green flames. The spec's type
     * already selects the column shape; this entry point only forces it for callers that pass a
     * plain NUKE spec.
     */
    public static void scheduleBalefire(ServerLevel level, BlockPos pos, ExplosionSpec spec) {
        schedule(level, pos, spec, ExplosionEngine.SHAPE_COLUMN);
    }

    private static void schedule(ServerLevel level, BlockPos pos, ExplosionSpec spec,
                                 ResourceLocation shapeId) {
        ExplosionSpec prepared = ExplosionEngine.prepare(level, pos, spec);
        if (prepared == null) return;

        BlastShape shape = ExplosionEngine.shape(shapeId);
        if (shape == null) shape = ExplosionEngine.shape(ExplosionEngine.resolveShape(prepared));
        if (shape == null) return;

        BlastJob job = shape.create(level, pos, prepared);
        job.start(level);
        NukeExplosionSavedData.get(level).add(shape.id(), pos, prepared, job);
    }

    /** Pending (not yet finished) blasts in this level. */
    public static int pending(ServerLevel level) {
        NukeExplosionSavedData data = NukeExplosionSavedData.peek(level);
        if (data == null) return 0;
        return data.size();
    }

    /** Cancels all pending blasts and releases their chunk tickets. */
    public static void clear(ServerLevel level) {
        NukeExplosionSavedData data = NukeExplosionSavedData.peek(level);
        if (data == null) return;
        data.cancelAll(level);
    }

    public static void tick(ServerLevel level) {
        NukeExplosionSavedData data = NukeExplosionSavedData.peek(level);
        if (data == null || data.isEmpty()) return;
        data.tick(level);
    }
}
