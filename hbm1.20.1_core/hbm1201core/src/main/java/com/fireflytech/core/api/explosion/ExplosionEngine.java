package com.fireflytech.core.api.explosion;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Explosion engine contract. The core installs a working default implementation during common
 * setup (instant and paced craters, fallout field, damage, shockwave); content modules add blocks,
 * aftermath effects and visuals through the registries here.
 */
public final class ExplosionEngine {

    private static final Logger LOGGER = LogUtils.getLogger();

    public interface Engine {

        /** Detonate according to the spec. Server side only; the engine ignores client levels. */
        void detonate(Level level, BlockPos pos, ExplosionSpec spec);

        /**
         * Detonate a large blast spread over multiple ticks: cratering, entity damage and fallout
         * are paced so one tick never pays for the whole blast. Engines that cannot pace fall back
         * to the immediate {@link #detonate}.
         */
        default void detonateScheduled(Level level, BlockPos pos, ExplosionSpec spec) {
            detonate(level, pos, spec);
        }

        /** Convenience for the old two-number call: a plain crater with fallout. */
        default void explode(Level level, BlockPos pos, float power, float radiation) {
            detonate(level, pos, ExplosionSpec.builder(ExplosionType.STANDARD)
                .radius(power)
                .radiation(radiation)
                .build());
        }
    }

    private static final Engine NO_OP = (level, pos, spec) -> { };

    /** Core built-in shape ids. */
    public static final ResourceLocation SHAPE_COLUMN =
        new ResourceLocation("fireflytechcore", "column");
    public static final ResourceLocation SHAPE_SPHERE =
        new ResourceLocation("fireflytechcore", "sphere");
    public static final ResourceLocation SHAPE_RAYS =
        new ResourceLocation("fireflytechcore", "rays");

    private static final List<IExplosionCallback> CALLBACKS = new CopyOnWriteArrayList<>();
    private static final List<ExplosionAftermath> AFTERMATH = new CopyOnWriteArrayList<>();
    private static final Map<ResourceLocation, BlastShape> SHAPES = new ConcurrentHashMap<>();

    private static final BlastMaterials DEFAULT_MATERIALS = new BlastMaterials() {
        @Override
        public net.minecraft.world.level.block.state.BlockState flame(boolean green) {
            return net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState();
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState sellafield() {
            return null;
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState convertCluster(
            net.minecraft.world.level.block.state.BlockState state) {
            return null;
        }
    };

    private static Engine engine = NO_OP;
    private static BlastMaterials materials = DEFAULT_MATERIALS;

    private ExplosionEngine() {}

    public static boolean isInstalled() {
        return engine != NO_OP;
    }

    public static void install(Engine impl) {
        if (impl == null) {
            LOGGER.warn("[fireflytechcore][explosion] ignoring null engine install");
            return;
        }
        if (engine != NO_OP) {
            LOGGER.warn("[fireflytechcore][explosion] engine already installed; replacing the previous one");
        }
        engine = impl;
    }

    /** Registers a post-detonation effect; call once during setup. */
    public static void addCallback(IExplosionCallback callback) {
        if (callback != null) CALLBACKS.add(callback);
    }

    public static List<IExplosionCallback> callbacks() {
        return CALLBACKS;
    }

    /** Content-supplied aftermath effects (water, rain, weather); called in registration order. */
    public static void addAftermath(ExplosionAftermath aftermath) {
        if (aftermath != null) AFTERMATH.add(aftermath);
    }

    public static List<ExplosionAftermath> aftermaths() {
        return AFTERMATH;
    }

    /** Content-supplied crater blocks. */
    public static void installMaterials(BlastMaterials impl) {
        if (impl != null) materials = impl;
    }

    public static BlastMaterials materials() {
        return materials;
    }

    // ------------------------------------------------------------------ shapes

    /** Registers a terrain job; call once during setup. Duplicate ids replace and log. */
    public static void registerShape(BlastShape shape) {
        if (shape == null || shape.id() == null) return;
        BlastShape previous = SHAPES.put(shape.id(), shape);
        if (previous != null) {
            LOGGER.warn("[fireflytechcore][explosion] shape {} registered twice; replacing",
                shape.id());
        }
    }

    @Nullable
    public static BlastShape shape(ResourceLocation id) {
        return id == null ? null : SHAPES.get(id);
    }

    public static Map<ResourceLocation, BlastShape> shapes() {
        return SHAPES;
    }

    public static ResourceLocation defaultShape(ExplosionType type) {
        if (type == ExplosionType.NUKE || type == ExplosionType.BALEFIRE) {
            return SHAPE_COLUMN;
        }
        return SHAPE_RAYS;
    }

    /** The spec's shape, or the type default when it did not set one. */
    public static ResourceLocation resolveShape(ExplosionSpec spec) {
        ResourceLocation explicit = spec.shape();
        return explicit != null ? explicit : defaultShape(spec.type());
    }

    // ------------------------------------------------------------------ lifecycle

    /**
     * Runs the {@code beforeExplosion} callbacks.
     *
     * @return the possibly modified spec, or null when a callback cancelled the blast
     */
    @Nullable
    public static ExplosionSpec prepare(ServerLevel level, BlockPos pos, ExplosionSpec spec) {
        ExplosionSpec current = spec;
        for (IExplosionCallback callback : CALLBACKS) {
            ExplosionContext context = new ExplosionContext(level, pos, current, 0,
                ExplosionContext.Phase.BEFORE);
            current = callback.beforeExplosion(context);
            if (current == null) return null;
        }
        return current;
    }

    /** Runs the {@code onBlastFinished} callbacks. */
    public static void notifyFinished(ServerLevel level, BlockPos pos, ExplosionSpec spec,
                                      int elapsedTicks) {
        ExplosionContext context = new ExplosionContext(level, pos, spec, elapsedTicks,
            ExplosionContext.Phase.FINISHED);
        for (IExplosionCallback callback : CALLBACKS) {
            callback.onBlastFinished(context);
        }
    }

    public static void detonate(Level level, BlockPos pos, ExplosionSpec spec) {
        if (spec == null) return;
        engine.detonate(level, pos, spec);
    }

    /** Spread a large blast over ticks; see {@link Engine#detonateScheduled}. */
    public static void detonateScheduled(Level level, BlockPos pos, ExplosionSpec spec) {
        if (spec == null) return;
        engine.detonateScheduled(level, pos, spec);
    }

    public static void explode(Level level, BlockPos pos, float power, float radiation) {
        detonate(level, pos, ExplosionSpec.builder(ExplosionType.STANDARD)
            .radius(power)
            .radiation(radiation)
            .build());
    }
}
