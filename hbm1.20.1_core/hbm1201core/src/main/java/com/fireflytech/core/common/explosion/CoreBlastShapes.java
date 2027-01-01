package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import com.fireflytech.core.api.explosion.BlastJob;
import com.fireflytech.core.api.explosion.BlastShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;

/**
 * Registers the core's built-in terrain shapes:
 *
 * <ul>
 *   <li>{@code fireflytechcore:column} — the HBM column/ring crater (default for nukes);</li>
 *   <li>{@code fireflytechcore:sphere} — clean sphere carve (debug);</li>
 *   <li>{@code fireflytechcore:rays} — the configured ray collectors.</li>
 * </ul>
 */
public final class CoreBlastShapes {

    private CoreBlastShapes() {}

    public static void register() {
        register(ExplosionEngine.SHAPE_COLUMN, ScheduledNukeExplosion::createColumn);
        register(ExplosionEngine.SHAPE_SPHERE, ScheduledNukeExplosion::createSphere);
        register(ExplosionEngine.SHAPE_RAYS, ScheduledNukeExplosion::createRays);
    }

    private static void register(ResourceLocation id, JobFactory factory) {
        ExplosionEngine.registerShape(new BlastShape() {
            @Override
            public ResourceLocation id() {
                return id;
            }

            @Override
            public BlastJob create(ServerLevel level, BlockPos center, ExplosionSpec spec) {
                return factory.create(center, spec, level.getRandom().nextLong());
            }
        });
    }

    private interface JobFactory {
        ScheduledNukeExplosion create(BlockPos center, ExplosionSpec spec, long id);
    }
}
