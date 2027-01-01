package com.fireflytech.core.api.radiation;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Radiation engine contract. The core installs a working default implementation during common
 * setup, so a module that only depends on {@code fireflytechcore} can read and write the field and
 * entity dose without installing anything.
 *
 * <p>Two quantities are involved and must not be mixed:</p>
 * <ul>
 *   <li><b>dose rate</b> — the ambient field at a position, in <b>RAD/s</b> (the old
 *       {@code ChunkRadiationHandler} unit). What a geiger counter shows and what spreads/decays
 *       in the world.</li>
 *   <li><b>dose</b> — radiation accumulated by an entity, in the old "rads" (0..
 *       {@link #MAX_DOSE}). What radiation sickness and damage are based on.</li>
 * </ul>
 *
 * <p>Exposure adds the field value once per second (the old per-tick {@code rad / 20} × 20), so
 * the two units stay consistent.</p>
 *
 * <p>Content hooks: {@link #registerEffect} adds per-second entity behaviour and
 * {@link #registerImmunity} extends the old {@code ContaminationUtil.isRadImmune} list.</p>
 */
public final class RadiationSystem {

    /** Old {@code HbmLivingProps} cap: dose is clamped to 0..2500. */
    public static final double MAX_DOSE = 2500.0D;

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Provides the radiation field and entity dose storage for a world. */
    public interface Engine {

        /** Ambient dose rate in RAD/s at a position, for a hypothetical entity standing there. */
        double doseRate(Level level, BlockPos pos);

        /** Apply a radiation pulse to the environment (used by explosions/reactors). */
        void pulse(Level level, BlockPos pos, double amount);

        /** Accumulated dose of an entity, in rads. */
        double dose(LivingEntity entity);

        /** Adds (or subtracts, for radaway) dose, clamped to 0..{@link #MAX_DOSE}. */
        void addDose(LivingEntity entity, double amount);

        /** Overwrites the dose, clamped to 0..{@link #MAX_DOSE}. */
        void setDose(LivingEntity entity, double dose);

        /** Field value of one chunk, in RAD/s. */
        default double field(Level level, ChunkPos chunk) {
            return 0.0D;
        }

        /** Overwrites one chunk's field value. */
        default void setField(Level level, ChunkPos chunk, double value) {
        }

        /** Adds contamination with a distance falloff over {@code radius} blocks. */
        default void pulseArea(Level level, BlockPos pos, double amount, double radius) {
            pulse(level, pos, amount);
        }

        /** Chunks at or above {@code threshold}, for world-destruction/fog passes. */
        default List<ChunkPos> hotChunks(Level level, double threshold) {
            return List.of();
        }

        /** Wipes the dimension's field. */
        default void clear(Level level) {
        }
    }

    private static final Engine NO_OP = new Engine() {
        @Override public double doseRate(Level level, BlockPos pos) { return 0.0; }
        @Override public void pulse(Level level, BlockPos pos, double amount) { }
        @Override public double dose(LivingEntity entity) { return 0.0; }
        @Override public void addDose(LivingEntity entity, double amount) { }
        @Override public void setDose(LivingEntity entity, double dose) { }
    };

    private static final List<RadiationEffect> EFFECTS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<LivingEntity>> IMMUNITIES = new CopyOnWriteArrayList<>();

    private static Engine engine = NO_OP;

    private RadiationSystem() {}

    /** Whether a real engine (not the no-op fallback) is installed. */
    public static boolean isInstalled() {
        return engine != NO_OP;
    }

    public static void install(Engine impl) {
        if (impl == null) {
            LOGGER.warn("[fireflytechcore][radiation] ignoring null engine install");
            return;
        }
        if (engine != NO_OP) {
            LOGGER.warn("[fireflytechcore][radiation] engine already installed; replacing the previous one");
        }
        engine = impl;
    }

    /** Registers a once-per-second entity hook; call once during setup. */
    public static void registerEffect(RadiationEffect effect) {
        if (effect != null) EFFECTS.add(effect);
    }

    public static List<RadiationEffect> effects() {
        return EFFECTS;
    }

    /** Extends the old {@code isRadImmune} list (the vanilla members are built in). */
    public static void registerImmunity(Predicate<LivingEntity> immunity) {
        if (immunity != null) IMMUNITIES.add(immunity);
    }

    /** Old {@code ContaminationUtil.isRadImmune}: vanilla undead/irradiated mobs plus hooks. */
    public static boolean isImmune(LivingEntity entity) {
        if (entity instanceof Zombie || entity instanceof Skeleton
            || entity instanceof MushroomCow || entity instanceof Ocelot) {
            return true;
        }
        for (Predicate<LivingEntity> immunity : IMMUNITIES) {
            if (immunity.test(entity)) return true;
        }
        return false;
    }

    /**
     * Runs the registered effects for one entity.
     *
     * @return true when any effect claimed the entity (skip the built-in sickness pass)
     */
    public static boolean applyEffects(ServerLevel level, LivingEntity entity, double dose,
                                       double doseRate) {
        boolean handled = false;
        for (RadiationEffect effect : EFFECTS) {
            if (effect.onSecond(level, entity, dose, doseRate)) handled = true;
        }
        return handled;
    }

    public static double doseRate(Level level, BlockPos pos) {
        return engine.doseRate(level, pos);
    }

    public static void pulse(Level level, BlockPos pos, double amount) {
        engine.pulse(level, pos, amount);
    }

    public static void pulseArea(Level level, BlockPos pos, double amount, double radius) {
        engine.pulseArea(level, pos, amount, radius);
    }

    public static double field(Level level, ChunkPos chunk) {
        return engine.field(level, chunk);
    }

    public static void setField(Level level, ChunkPos chunk, double value) {
        engine.setField(level, chunk, value);
    }

    public static List<ChunkPos> hotChunks(Level level, double threshold) {
        return engine.hotChunks(level, threshold);
    }

    public static void clear(Level level) {
        engine.clear(level);
    }

    public static double dose(LivingEntity entity) {
        return engine.dose(entity);
    }

    public static void addDose(LivingEntity entity, double amount) {
        if (amount != 0.0) engine.addDose(entity, amount);
    }

    public static void setDose(LivingEntity entity, double dose) {
        engine.setDose(entity, dose);
    }
}
