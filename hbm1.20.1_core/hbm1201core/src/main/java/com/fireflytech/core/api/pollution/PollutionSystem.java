package com.fireflytech.core.api.pollution;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Pollution engine facade. The core installs a working default implementation during common
 * setup, so a module that only depends on {@code fireflytechcore} can read and write pollution
 * without installing anything.
 *
 * <p>The four channels are the old {@code PollutionHandler} ones: soot, poison, heavy metal and
 * fallout, stored on a 64×64 block grid per dimension (see the core storage). Values are unitless
 * levels; the old destruction threshold is 15 poison.</p>
 *
 * <pre>{@code
 * PollutionSystem.add(level, pos, PollutionType.SOOT, 5.0F);
 * float soot = PollutionSystem.get(level, pos, PollutionType.SOOT);
 * }</pre>
 */
public final class PollutionSystem {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Storage backend. A content module may replace it, but the default is complete. */
    public interface Engine {

        void add(Level level, BlockPos pos, PollutionType type, float amount);

        void set(Level level, BlockPos pos, PollutionType type, float amount);

        float get(Level level, BlockPos pos, PollutionType type);

        void clear(Level level);
    }

    private static final Engine NO_OP = new Engine() {
        @Override public void add(Level level, BlockPos pos, PollutionType type, float amount) { }
        @Override public void set(Level level, BlockPos pos, PollutionType type, float amount) { }
        @Override public float get(Level level, BlockPos pos, PollutionType type) { return 0.0F; }
        @Override public void clear(Level level) { }
    };

    private static final List<PollutionEffect> EFFECTS = new CopyOnWriteArrayList<>();

    /**
     * Old {@code FT_Polluting}: per-fluid coefficients. The value is the pollution added per
     * millibucket, <em>before</em> the config multiplier (which {@link #add} applies).
     */
    public record FluidProfile(Map<PollutionType, Float> burn, Map<PollutionType, Float> release) {
        public static final FluidProfile NONE = new FluidProfile(Map.of(), Map.of());

        public FluidProfile {
            burn = Map.copyOf(burn);
            release = Map.copyOf(release);
        }
    }

    private static final Map<Fluid, FluidProfile> FLUID_PROFILES = new ConcurrentHashMap<>();
    private static volatile Supplier<MobEffect> leadEffect;

    private static Engine engine = NO_OP;

    private PollutionSystem() {}

    /** Whether a real engine (not the no-op fallback) is installed. */
    public static boolean isInstalled() {
        return engine != NO_OP;
    }

    public static void install(Engine impl) {
        if (impl == null) {
            LOGGER.warn("[fireflytechcore][pollution] ignoring null engine install");
            return;
        }
        if (engine != NO_OP) {
            LOGGER.warn("[fireflytechcore][pollution] engine already installed; replacing the previous one");
        }
        engine = impl;
    }

    /** Registers a content-side effect; call once during setup. */
    public static void registerEffect(PollutionEffect effect) {
        if (effect != null) EFFECTS.add(effect);
    }

    public static List<PollutionEffect> effects() {
        return EFFECTS;
    }

    /** Adds {@code amount} (multiplied by the config) to the cell containing {@code pos}. */
    public static void add(Level level, BlockPos pos, PollutionType type, float amount) {
        if (level instanceof ServerLevel) engine.add(level, pos, type, amount);
    }

    public static void set(Level level, BlockPos pos, PollutionType type, float amount) {
        if (level instanceof ServerLevel) engine.set(level, pos, type, amount);
    }

    public static float get(Level level, BlockPos pos, PollutionType type) {
        return level instanceof ServerLevel ? engine.get(level, pos, type) : 0.0F;
    }

    public static void clear(Level level) {
        if (level instanceof ServerLevel) engine.clear(level);
    }

    // ------------------------------------------------------------------ heavy metal effect

    /**
     * Content hook: the {@code MobEffect} applied by heavy-metal pollution. The core default pass
     * applies it at the old thresholds; without a content module lead poisoning is simply skipped.
     */
    public static void installLeadEffect(Supplier<MobEffect> supplier) {
        leadEffect = supplier;
    }

    public static MobEffect leadEffect() {
        Supplier<MobEffect> supplier = leadEffect;
        return supplier == null ? null : supplier.get();
    }

    // ------------------------------------------------------------------ fluid traits

    /** Registers (or replaces) a fluid's old {@code FT_Polluting} profile. */
    public static void registerFluid(Fluid fluid, FluidProfile profile) {
        if (fluid == null || profile == null) return;
        if (profile.burn().isEmpty() && profile.release().isEmpty()) {
            FLUID_PROFILES.remove(fluid);
        } else {
            FLUID_PROFILES.put(fluid, profile);
        }
    }

    public static FluidProfile fluidProfile(Fluid fluid) {
        if (fluid == null) return FluidProfile.NONE;
        return FLUID_PROFILES.getOrDefault(fluid, FluidProfile.NONE);
    }

    /** Old {@code FluidReleaseType.BURN}; {@code amount} is in millibuckets. */
    public static void burnFluid(Level level, BlockPos pos, Fluid fluid, float amount) {
        applyProfile(level, pos, fluidProfile(fluid).burn(), amount);
    }

    /** Old {@code FluidReleaseType.SPILL}; {@code amount} is in millibuckets. */
    public static void releaseFluid(Level level, BlockPos pos, Fluid fluid, float amount) {
        applyProfile(level, pos, fluidProfile(fluid).release(), amount);
    }

    private static void applyProfile(Level level, BlockPos pos,
                                     Map<PollutionType, Float> coefficients, float amount) {
        if (amount <= 0.0F || coefficients.isEmpty()) return;
        for (Map.Entry<PollutionType, Float> entry : coefficients.entrySet()) {
            add(level, pos, entry.getKey(), entry.getValue() * amount);
        }
    }

    /** Drops every fluid profile; used by the debug self-test. */
    public static void clearFluidProfiles() {
        FLUID_PROFILES.clear();
    }
}
