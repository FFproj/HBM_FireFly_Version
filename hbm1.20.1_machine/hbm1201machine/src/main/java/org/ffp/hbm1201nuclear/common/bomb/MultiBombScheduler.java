package org.ffp.hbm1201nuclear.common.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.hazard.ProtectionClass;
import com.fireflytech.core.api.hazard.ProtectionRegistry;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tick queue for the multi purpose bomb's secondary effects.
 *
 * <p>The old {@code BombMulti} spawned 50 cluster submunitions (a ballistic bullet each) and one
 * {@code EntityMist} for the gas pellet. The port has no bullet entities, so the submunitions are
 * emulated as the same number of delayed 7.5-radius blasts scattered around the bomb, and the
 * mist as a decaying damage/particle volume. Both are short-lived (at most 150 ticks) and do not
 * need to survive a reload, so the queue is in-memory and keyed weakly by level.</p>
 */
public final class MultiBombScheduler {

    /** Old {@code EntityMist.maxAge}. */
    private static final int GAS_DURATION = 150;
    /** Old {@code XFactoryCatapult.LAMBDA_SUBMUNITION} explosion power. */
    private static final float CLUSTER_POWER = 7.5F;
    /** Old chlorine toxin: 2 damage per second at full intensity. */
    private static final float GAS_DAMAGE = 2.0F;

    private static final Map<ServerLevel, List<Task>> QUEUES = new WeakHashMap<>();

    private MultiBombScheduler() {}

    /** Runs the action once after {@code delay} ticks. */
    public static void after(ServerLevel level, int delay, Runnable action) {
        queue(level).add(new Task(Math.max(1, delay), 0, 1, action));
    }

    /** Runs the action every {@code interval} ticks, {@code times} times. */
    public static void repeat(ServerLevel level, int delay, int interval, int times,
                              Runnable action) {
        queue(level).add(new Task(Math.max(1, delay), Math.max(1, interval),
            Math.max(1, times), action));
    }

    /** Old {@code ExplosionChaos.cluster}: the explosive-pellet submunitions. */
    public static void cluster(ServerLevel level, BlockPos pos, int count) {
        for (int i = 0; i < count; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = level.random.nextDouble() * 4.0D;
            BlockPos target = pos.offset(
                (int) Math.round(Math.cos(angle) * distance),
                level.random.nextInt(3) - 1,
                (int) Math.round(Math.sin(angle) * distance));
            // Old bullets had gravity 0.025 and started at 0.375 blocks/tick, so they rained back
            // down over roughly half a second.
            int delay = 5 + level.random.nextInt(26);
            after(level, delay, () -> ExplosionEngine.detonateScheduled(level, target,
                ExplosionSpec.builder(ExplosionType.STANDARD)
                    .radius(CLUSTER_POWER)
                    .crater(true)
                    .fire(false)
                    .radiation(0.0F)
                    .build()));
        }
    }

    /** Old {@code EntityMist} filled with chlorine: a 150-tick damage/particle volume. */
    public static void gas(ServerLevel level, BlockPos pos, int gasCloud) {
        // Old BombMulti: setArea(gasCloud * 15 / 50, gasCloud * 7.5 / 50).
        float width = gasCloud * 15.0F / 50.0F;
        float height = gasCloud * 7.5F / 50.0F;
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        double halfWidth = width * 0.5D;
        double halfHeight = height * 0.5D;

        DustParticleOptions dust = new DustParticleOptions(
            new Vector3f(0.729F, 0.710F, 0.447F), 2.0F);
        int[] age = {0};
        repeat(level, 1, 1, GAS_DURATION, () -> {
            int tick = age[0]++;
            float intensity = 1.0F - (float) tick / GAS_DURATION;

            AABB box = new AABB(x - halfWidth, y - halfHeight, z - halfWidth,
                x + halfWidth, y + halfHeight, z + halfWidth);
            if (level.getGameTime() % 20L == 0L) {
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (ProtectionRegistry.hasProtection(entity, ProtectionClass.GAS_LUNG)) {
                        continue;
                    }
                    entity.hurt(level.damageSources().magic(), GAS_DAMAGE * intensity);
                }
            }
            level.sendParticles(dust, x, y, z, 3, halfWidth * 0.6D, halfHeight * 0.6D,
                halfWidth * 0.6D, 0.0D);
        });
    }

    public static int pending(ServerLevel level) {
        List<Task> tasks = QUEUES.get(level);
        return tasks == null ? 0 : tasks.size();
    }

    public static void clear(ServerLevel level) {
        List<Task> tasks = QUEUES.get(level);
        if (tasks != null) tasks.clear();
    }

    public static void tick(ServerLevel level) {
        List<Task> tasks = QUEUES.get(level);
        if (tasks == null || tasks.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Task task : tasks) {
            if (--task.delay <= 0) due.add(task);
        }
        for (Task task : due) {
            try {
                task.action.run();
            } catch (RuntimeException ignored) {
                // A failing secondary effect must not stall the queue.
            }
            if (--task.remaining <= 0) {
                tasks.remove(task);
            } else {
                task.delay = task.interval;
            }
        }
    }

    private static List<Task> queue(ServerLevel level) {
        return QUEUES.computeIfAbsent(level, ignored -> new ArrayList<>());
    }

    private static final class Task {
        private int delay;
        private final int interval;
        private int remaining;
        private final Runnable action;

        private Task(int delay, int interval, int remaining, Runnable action) {
            this.delay = delay;
            this.interval = interval;
            this.remaining = remaining;
            this.action = action;
        }
    }
}
