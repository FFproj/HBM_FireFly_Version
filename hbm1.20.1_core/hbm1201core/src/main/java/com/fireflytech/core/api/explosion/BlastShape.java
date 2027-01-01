package com.fireflytech.core.api.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/**
 * Terrain/scheduling strategy selected by {@link ExplosionSpec#shape()}.
 *
 * <p>Core ships {@code fireflytechcore:column} (the HBM column/ring crater),
 * {@code fireflytechcore:sphere} (debug sphere) and {@code fireflytechcore:rays} (the ray collectors).
 * An addon registers its own id and returns a {@link BlastJob}; the core scheduler handles the
 * chunk tickets, persistence and per-tick pacing.</p>
 */
public interface BlastShape {

    ResourceLocation id();

    BlastJob create(ServerLevel level, BlockPos center, ExplosionSpec spec);
}
