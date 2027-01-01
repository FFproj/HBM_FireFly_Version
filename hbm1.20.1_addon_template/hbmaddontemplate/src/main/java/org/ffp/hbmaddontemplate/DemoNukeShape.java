package org.ffp.hbmaddontemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.api.explosion.BlastJob;
import com.fireflytech.core.api.explosion.BlastShape;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;

/**
 * Reference custom blast shape: a horizontal hollow ring instead of the core's column/sphere.
 *
 * <p>The point of the example is the contract, not the terrain: core owns scheduling, chunk
 * tickets and persistence; this class only writes blocks and saves its cursor. A reloaded job
 * resumes from the saved {@code x/z} without re-running {@link #start}.</p>
 */
public final class DemoNukeShape implements BlastShape {

    public static final ResourceLocation ID =
        new ResourceLocation(AddonTemplate.MODID, "demo_ring");

    public static void register() {
        ExplosionEngine.registerShape(new DemoNukeShape());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public BlastJob create(ServerLevel level, BlockPos center, ExplosionSpec spec) {
        return new DemoRingJob(center, Math.max(1, Math.round(spec.radius())));
    }

    /** Deterministic square spiral; saves only the cursor, so the crater resumes after a reload. */
    private static final class DemoRingJob implements BlastJob {

        private static final int COLUMNS_PER_TICK = 96;

        private final BlockPos center;
        private final int radius;
        private int x;
        private int z;
        private boolean done;

        DemoRingJob(BlockPos center, int radius) {
            this.center = center.immutable();
            this.radius = radius;
            this.x = -radius;
            this.z = -radius;
        }

        @Override
        public void start(ServerLevel level) {
            // No one-shot effects in this demo.
        }

        @Override
        public boolean tick(ServerLevel level) {
            int budget = COLUMNS_PER_TICK;
            while (budget-- > 0 && !done) {
                int dx = x;
                int dz = z;
                advance();

                double distance = Math.sqrt((double) dx * dx + (double) dz * dz);
                if (distance > radius || distance < radius * 0.7D) continue;

                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    // Bedrock and other unbreakable blocks are left alone.
                    if (state.getDestroySpeed(level, pos) < 0.0F) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            return done;
        }

        private void advance() {
            if (++z > radius) {
                z = -radius;
                if (++x > radius) done = true;
            }
        }

        @Override
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("x", x);
            tag.putInt("z", z);
            tag.putBoolean("done", done);
            return tag;
        }

        @Override
        public void load(CompoundTag tag) {
            x = tag.getInt("x");
            z = tag.getInt("z");
            done = tag.getBoolean("done");
        }
    }
}
