package com.fireflytech.core.api.rbmk;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;

/**
 * Public facade over the core reactor manager. Content block entities register/unregister their
 * columns here; everything else reads reactors through {@link #find} or {@link #reactors}.
 *
 * <p>The core installs a working manager during common setup, so a core-only installation answers
 * every query with an empty result instead of throwing.</p>
 */
public final class RbmkReactors {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Service implemented by {@code common.rbmk.RbmkManager}. */
    public interface Engine {

        void register(ServerLevel level, RbmkColumn column);

        void unregister(Level level, BlockPos pos);

        @Nullable RbmkReactor find(Level level, BlockPos pos);

        Collection<RbmkReactor> reactors(Level level);

        void tick(ServerLevel level);

        void clear(Level level);

        boolean setInsertion(Level level, int x, int z, double value);

        double insertion(Level level, int x, int z);

        void meltdown(Level level, BlockPos pos, RbmkMeltdownCause cause);
    }

    private static final Engine NO_OP = new Engine() {
        @Override public void register(ServerLevel level, RbmkColumn column) { }
        @Override public void unregister(Level level, BlockPos pos) { }
        @Override public @Nullable RbmkReactor find(Level level, BlockPos pos) { return null; }
        @Override public Collection<RbmkReactor> reactors(Level level) { return Collections.emptyList(); }
        @Override public void tick(ServerLevel level) { }
        @Override public void clear(Level level) { }
        @Override public boolean setInsertion(Level level, int x, int z, double value) { return false; }
        @Override public double insertion(Level level, int x, int z) { return 0.0D; }
        @Override public void meltdown(Level level, BlockPos pos, RbmkMeltdownCause cause) { }
    };

    private static volatile Engine engine = NO_OP;

    private RbmkReactors() {}

    public static boolean isInstalled() {
        return engine != NO_OP;
    }

    public static void install(Engine impl) {
        if (impl == null) {
            LOGGER.warn("[fireflytechcore][rbmk] ignoring null engine install");
            return;
        }
        if (engine != NO_OP) {
            LOGGER.warn("[fireflytechcore][rbmk] engine already installed; replacing the previous one");
        }
        engine = impl;
    }

    /** Registers or replaces one column and marks its reactor dirty. Server thread only. */
    public static void register(ServerLevel level, RbmkColumn column) {
        if (level != null && column != null) engine.register(level, column);
    }

    public static void unregister(Level level, BlockPos pos) {
        if (level != null && pos != null) engine.unregister(level, pos);
    }

    public static @Nullable RbmkReactor find(Level level, BlockPos pos) {
        return level == null || pos == null ? null : engine.find(level, pos);
    }

    public static Collection<RbmkReactor> reactors(Level level) {
        return level == null ? Collections.emptyList() : engine.reactors(level);
    }

    /** Called by the core server tick driver; do not call from content code. */
    public static void tick(ServerLevel level) {
        if (level != null) engine.tick(level);
    }

    public static void clear(Level level) {
        if (level != null) engine.clear(level);
    }

    public static boolean setInsertion(Level level, int x, int z, double value) {
        return level != null && engine.setInsertion(level, x, z, value);
    }

    public static double insertion(Level level, int x, int z) {
        return level == null ? 0.0D : engine.insertion(level, x, z);
    }

    public static void meltdown(Level level, BlockPos pos, RbmkMeltdownCause cause) {
        if (level != null && pos != null) engine.meltdown(level, pos, cause);
    }
}
