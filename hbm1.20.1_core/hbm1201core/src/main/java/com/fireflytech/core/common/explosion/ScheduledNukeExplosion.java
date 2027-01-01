package com.fireflytech.core.common.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.mojang.logging.LogUtils;
import com.fireflytech.core.api.explosion.ExplosionAftermath;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.api.explosion.IExplosionCallback;
import com.fireflytech.core.api.explosion.RayMode;
import com.fireflytech.core.common.config.Config;
import com.fireflytech.core.common.radiation.RadiationExposure;
import com.fireflytech.core.common.satellite.SatelliteDetection;
import org.slf4j.Logger;

import java.util.Comparator;
import java.util.List;

/**
 * One large blast spread over ticks, the old {@code EntityNukeExplosionMK5}.
 *
 * <p>The entity shell mirrors the old update order exactly:</p>
 * <ol>
 *   <li>airburst radiation for the first nine ticks (old only radiated once the ray object existed);</li>
 *   <li>{@code ExplosionNukeGeneric.dealDamage} every tick (linear falloff, line of sight,
 *       knockback, fire);</li>
 *   <li>{@link BalefireColumnRay} for every nuclear blast: the old {@code ExplosionBalefire}
 *       square spiral of vertical shafts, accelerating like {@code EntityBalefire} and capped by
 *       {@link Config#explosionMsPerTick} so a large radius cannot freeze the tick;</li>
 *   <li>non-nuclear scheduled blasts keep the configured {@link LegacyNukeRay} collectors;</li>
 *   <li>after the crater: spawn the old {@code EntityFalloutRain} and die.</li>
 * </ol>
 *
 * <p>The user's "ring scheme" (2026-11-17): every warhead — Little Boy, Tsar (manual/full), N²,
 * the generic nuke and the nuclear creeper — carves the Balefire column field instead of the MK5
 * ray bowl. The Balefire keeps its green flames; the others place vanilla fire. The fallout,
 * pollution, crater biomes and fog form a concentric ring of 1.25× the blast radius (see
 * {@code FalloutRainEntity#falloutScale}).</p>
 *
 * <p>Chunk tickets keep the blast square loaded while it runs; 1.7.10 loaded chunks synchronously,
 * 1.20.1 streams them through region tickets instead. The per-nuke {@code [nuke]} log line reports
 * rays, chunks, blocks and the time spent in each phase so the port can be benchmarked.</p>
 */
public final class ScheduledNukeExplosion implements com.fireflytech.core.api.explosion.BlastJob {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Ticket value; the comparator only orders tickets, the value is the blast id so overlapping
     * blasts can remove their own tickets independently.
     */
    private static final TicketType<Long> TICKET =
        TicketType.create("hbm1201_nuke", Comparator.comparingLong(Long::longValue));

    /** Ticks the sphere carve may wait for its chunk before the engine force-loads it. */
    private static final int STALL_TICKS_BEFORE_LOAD = 40;

    /** Old {@code EntityNukeExplosionMK5#radiate} numerator. */
    private static final double AIRBURST_RADIATION = 2_500_000.0D;

    private enum Phase { BREAKING, DONE }

    /** Terrain strategy selected by {@link ExplosionEngine#resolveShape(ExplosionSpec)}. */
    private enum ShapeMode { AUTO, COLUMN, SPHERE, RAYS }

    private final long id;
    private final BlockPos center;
    private final ExplosionSpec spec;
    private final ShapeMode shapeMode;
    /** Old {@code length}: how far one ray may march, equal to the spec radius. */
    private final int length;
    /** Old {@code strength}: 2 × radius, the resistance budget of one ray. */
    private final int strength;
    /** Old {@code statFac}: {@code ceil(100000 / strength)} spiral points × 10 per tick. */
    private final int speed;
    /** Old {@code gspNumMax}: 2.5π·strength² spiral points, for the start log only. */
    private final int rayCount;
    private final int chunkRadius;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private Phase phase = Phase.BREAKING;
    private NukeRay ray;
    private int age;
    private boolean ticketsAdded;
    /** Initial chunk field deposited at detonation (see {@link FalloutField}). */
    private boolean earlyFieldDone;
    /** Inner chunk radius already covered by the initial field; the rain skips it. */
    private int earlyFieldChunkRadius;
    /** Shockwave ring cursor, persisted with the blast. */
    private boolean shockwaveStarted;
    private boolean shockwaveDone;
    private int shockwaveRadius;
    private int shockwaveX;
    private int shockwaveZ;
    private int stalledTicks;
    private int stallChunkX;
    private int stallChunkZ;

    /** Clean sphere carve for non-nuclear debug blasts; nuclear blasts always use columns. */
    private final boolean spherical;
    private int sphereLayer;
    private int sphereX;
    private int sphereZ;

    /** Collector selection for non-nuclear blasts (debug/benchmark); nukes always use columns. */
    private final RayMode rayMode;
    /**
     * Old {@code ExplosionBalefire} flame selection: true = the green {@code balefire} block,
     * false = vanilla fire. Every nuclear blast uses the same column/ring terrain engine; only
     * the flame differs (the Balefire bomb keeps its green flames).
     */
    private final boolean balefire;
    private long startedNanos;
    /** First tick/time at which the crater became visible (the PARALLEL collector streams). */
    private int firstBlockTick;
    private long firstBlockMillis;

    private ScheduledNukeExplosion(long id, BlockPos center, ExplosionSpec spec,
                                   boolean spherical) {
        this(id, center, spec, spherical, Config.explosionRayMode, false, ShapeMode.AUTO);
    }

    private ScheduledNukeExplosion(long id, BlockPos center, ExplosionSpec spec,
                                   boolean spherical, RayMode rayMode) {
        this(id, center, spec, spherical, rayMode, false, ShapeMode.AUTO);
    }

    private ScheduledNukeExplosion(long id, BlockPos center, ExplosionSpec spec,
                                   boolean spherical, RayMode rayMode,
                                   boolean balefire, ShapeMode shapeMode) {
        this.id = id;
        this.center = center.immutable();
        this.spec = spec;
        this.shapeMode = shapeMode;
        this.length = Math.max(1, Math.round(spec.radius()));
        this.strength = 2 * this.length;
        this.speed = (int) Math.ceil(100_000.0D / this.strength);
        this.rayCount = (int) (2.5D * Math.PI * this.strength * this.strength);
        this.chunkRadius = Math.max(1, (this.length + 15) >> 4);
        this.spherical = shapeMode == ShapeMode.SPHERE
            || (shapeMode == ShapeMode.AUTO && spherical);
        this.rayMode = rayMode;
        // A BALEFIRE spec always gets the green flame, even if it was scheduled through the
        // generic factory; NUKE specs keep vanilla fire unless createBalefire forces green.
        this.balefire = balefire || spec.type() == ExplosionType.BALEFIRE;
        this.sphereX = -this.length;
        this.sphereZ = -this.length;
    }

    public static ScheduledNukeExplosion create(BlockPos center, ExplosionSpec spec, long id) {
        // Every nuclear blast uses the Balefire column/ring engine; the experimental sphere
        // carve stays available for non-nuclear scheduled blasts and explicit debug factories.
        boolean spherical = Config.explosionSphericalCrater
            && spec.type() != ExplosionType.NUKE
            && spec.type() != ExplosionType.BALEFIRE;
        return new ScheduledNukeExplosion(id, center, spec, spherical);
    }

    /** Explicit-mode factory, used by the debug selftest to exercise the sphere carve. */
    public static ScheduledNukeExplosion create(BlockPos center, ExplosionSpec spec, long id,
                                                boolean spherical) {
        return new ScheduledNukeExplosion(id, center, spec, spherical);
    }

    /** Explicit-mode factory used by the benchmark command. */
    public static ScheduledNukeExplosion create(BlockPos center, ExplosionSpec spec, long id,
                                                boolean spherical, RayMode mode) {
        return new ScheduledNukeExplosion(id, center, spec, spherical, mode);
    }

    /** Column/ring crater for any spec (the {@code fireflytechcore:column} shape). */
    public static ScheduledNukeExplosion createColumn(BlockPos center, ExplosionSpec spec,
                                                      long id) {
        return new ScheduledNukeExplosion(id, center, spec, false, Config.explosionRayMode,
            false, ShapeMode.COLUMN);
    }

    /** Clean sphere carve for any spec (the {@code fireflytechcore:sphere} shape). */
    public static ScheduledNukeExplosion createSphere(BlockPos center, ExplosionSpec spec,
                                                      long id) {
        return new ScheduledNukeExplosion(id, center, spec, true, Config.explosionRayMode,
            false, ShapeMode.SPHERE);
    }

    /** Configured ray collector for any spec (the {@code fireflytechcore:rays} shape). */
    public static ScheduledNukeExplosion createRays(BlockPos center, ExplosionSpec spec,
                                                    long id) {
        return new ScheduledNukeExplosion(id, center, spec, false, Config.explosionRayMode,
            false, ShapeMode.RAYS);
    }

    /**
     * Old {@code EntityBalefire}: the column/ring terrain engine with green flames. Every nuclear
     * blast uses that engine; this factory only forces the green flame (a BALEFIRE spec already
     * implies it).
     */
    public static ScheduledNukeExplosion createBalefire(BlockPos center, ExplosionSpec spec,
                                                        long id) {
        return new ScheduledNukeExplosion(id, center, spec, false, Config.explosionRayMode,
            true, ShapeMode.COLUMN);
    }

    /** Start effects, matching the old entity spawn (the first onUpdate happens next tick). */
    public void start(ServerLevel level) {
        startedNanos = System.nanoTime();
        addTickets(level);
        // The old fallout rain only spawned after the crater; for a multi-minute Tsar that left
        // the area without radiation. Deposit the field now, over the already-ticketed R area.
        ensureEarlyField(level);
        ensureShockwave();
        // Freeze neighbour/fluid updates around the blast so water cannot flow back into the
        // crater while a multi-minute column carve is still running (full Tsar).
        if (Config.explosionBlastFreeze) {
            NuclearBlastFreeze.freeze(level, id, center, length + 16);
        }
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;

        if (spec.sound() != null && !spec.spawnCloud()) {
            // Old MK5 itself played no sound; the Torex/muke renderer owns the client boom.
            level.playSound(null, x, y, z, SoundEvent.createVariableRangeEvent(spec.sound()),
                SoundSource.BLOCKS, 4.0F, 1.0F);
        }
        for (IExplosionCallback callback : ExplosionEngine.callbacks()) {
            callback.afterExplosion(level, x, y, z, spec);
        }
        // Old MK5: report every detonation to the UWB emission detector satellite
        // (SatelliteDetector.DURATION_HIGH / BurstIntensity.HIGH).
        SatelliteDetection.report(level, SatelliteDetection.DURATION_HIGH,
            SatelliteDetection.Intensity.HIGH, x, z);
        int displayRays = isNuclear() || rayMode == RayMode.COLUMN
            || rayMode == RayMode.SNAPSHOT
            ? length * length * 4 : rayCount;
        LOGGER.info("[nuke] start R={} strength={} rays={} speed={} mode={}",
            length, strength, displayRays, speed, modeName());
    }

    /**
     * Deposits the initial field once. On a reload the saved blast never calls {@link #start()},
     * so {@link #tick(ServerLevel)} calls this too; the flag prevents a second deposit.
     */
    private void ensureEarlyField(ServerLevel level) {
        if (earlyFieldDone) return;
        earlyFieldDone = true;
        if (!Config.explosionChunkFallout || !wantsField(spec, balefire)) return;
        earlyFieldChunkRadius = FalloutField.depositInitial(level, center, spec, balefire);
    }

    private void ensureShockwave() {
        if (shockwaveStarted) return;
        shockwaveStarted = true;
        if (!Config.explosionShockwaveFragile || !isNuclear() || !spec.crater()) {
            shockwaveDone = true;
            return;
        }
        int configured = Config.explosionShockwaveRange;
        shockwaveRadius = configured > 0 ? Math.max(this.length + 1, configured)
            : Math.max(this.length + 1, (int) Math.ceil(this.spec.radius() * 1.25D
                * Config.explosionFalloutRange / 100.0D));
        shockwaveX = -shockwaveRadius;
        shockwaveZ = -shockwaveRadius;
    }

    /**
     * Walks the square cursor once per tick and breaks fragile blocks in the R..outer ring.
     * Runs alongside the column carve; finishing the ring is required before {@code finish()}.
     */
    private void processShockwave(ServerLevel level) {
        if (shockwaveDone) return;
        long deadline = System.nanoTime() + Math.max(1, Config.explosionMsPerTick / 2)
            * 1_000_000L;
        while (!shockwaveDone && System.nanoTime() < deadline) {
            int x = shockwaveX;
            int z = shockwaveZ;
            advanceShockwave();
            double dist = Math.sqrt((double) x * x + (double) z * z);
            if (dist < this.length || dist > shockwaveRadius) continue;
            BlockPos pos = center.offset(x, 0, z);
            if (!level.isLoaded(pos)) continue;
            ShockwavePass.breakColumn(level, pos.getX(), pos.getZ(), dist,
                this.length, shockwaveRadius);
        }
    }

    private void advanceShockwave() {
        if (++shockwaveZ > shockwaveRadius) {
            shockwaveZ = -shockwaveRadius;
            if (++shockwaveX > shockwaveRadius) {
                shockwaveDone = true;
            }
        }
    }

    public RayMode mode() {
        return rayMode;
    }

    /** Every nuclear blast uses the Balefire column/ring engine, regardless of nuke.rayMode. */
    private boolean isNuclear() {
        return spec.type() == ExplosionType.NUKE || spec.type() == ExplosionType.BALEFIRE;
    }

    private String modeName() {
        // Separate return: reference-typed ternary arms confuse the dev verifier.
        if (balefire) return "BALEFIRE";
        if (isNuclear()) return "COLUMN";
        return rayMode.name();
    }

    /** @return true when the blast is complete and can be removed from the saved data. */
    public boolean tick(ServerLevel level) {
        addTickets(level);
        // A blast loaded from disk did not run start(); deposit the initial field on its first
        // tick instead. The saved flag prevents a double deposit.
        ensureEarlyField(level);
        ensureShockwave();
        // Refresh on reload too: the saved blast does not call start() again.
        if (Config.explosionBlastFreeze) {
            NuclearBlastFreeze.freeze(level, id, center, length + 16);
        }
        age++;
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;

        if (this.spherical) {
            applyBlastDamage(level, x, y, z);
            breakSphere(level);
            return phase == Phase.DONE;
        }

        // Old onUpdate order: radiate (only once the ray object exists), dealDamage, then the ray.
        if (ray != null && age < 10 && strength >= 75 && spec.radiation() > 0.0F) {
            airburstRadiation(level);
        }
        applyBlastDamage(level, x, y, z);
        processShockwave(level);

        // Old MK4: first update converts zombies and starts the water evaporate pass before the
        // crater (this port runs it while the crater streams; the final blocks are the same).
        // Content modules supply both effects through ExplosionAftermath.
        if (this.age == 1) {
            for (ExplosionAftermath aftermath : ExplosionEngine.aftermaths()) {
                aftermath.onCraterStart(level, center, length, spec, balefire);
            }
        }

        if (!this.balefire && !spec.crater()) {
            // Crater disabled (e.g. the nuclear creeper under mobGriefing=false): keep the
            // damage/radiation/fallout, but do not run the ray carve.
            phase = Phase.DONE;
            return true;
        }

        if (ray == null) {
            // Old ExplosionNukeRayBatched used the floored entity position as the ray origin.
            ray = createRay(level);
        }

        if (ray.isComplete()) {
            if (!shockwaveDone) return false;
            phase = Phase.DONE;
            return true;
        }

        // Old cacheChunksTick: at most speed*10 spiral points, no millisecond limit.
        ray.collectTick(speed * 10);
        // Old destructionTick: whole chunks nearest first until the ms budget runs out. The
        // parallel collector applies whatever the workers have already published, so the crater
        // grows while the remaining rays are still being traced.
        ray.destroyTick(System.nanoTime() + Config.explosionMsPerTick * 1_000_000L);
        if (firstBlockMillis == 0L && ray.blocksRemoved() > 0) {
            firstBlockTick = age;
            firstBlockMillis = startedNanos == 0L ? 0L
                : Math.max(1L, (System.nanoTime() - startedNanos) / 1_000_000L);
        }

        if (ray.isComplete()) {
            if (!shockwaveDone) return false;
            phase = Phase.DONE;
            return true;
        }
        return false;
    }

    /** Whether the chunk field is written; see {@link ExplosionSpec#falloutField()}. */
    public static boolean wantsField(ExplosionSpec spec, boolean balefire) {
        return spec.falloutField() || (balefire && Config.explosionBalefireFallout);
    }

    /**
     * Whether the fallout-rain aftermath runs; see {@link ExplosionSpec#falloutRain()}.
     * The Balefire has radiation 0 but gets the same aftermath through
     * {@code explosion.balefireFallout} (port extra, no airburst radiation is added).
     */
    public static boolean wantsFallout(ExplosionSpec spec, boolean balefire) {
        return spec.falloutRain() || (balefire && Config.explosionBalefireFallout);
    }

    /**
     * Chunk-field strength for the fallout pass. Normal warheads use their airburst radiation
     * value; the Balefire keeps airburst radiation at 0 but gets a field from its blast radius so
     * the fog/world destruction still happen ({@code nuke.balefireRadiation}).
     */
    public static float falloutRadiation(ExplosionSpec spec, boolean balefire) {
        if (spec.radiation() > 0.0F) return spec.radiation();
        if (balefire && Config.explosionBalefireFallout) {
            return (float) (spec.radius() * Config.explosionBalefireRadiation);
        }
        return 0.0F;
    }

    /** Called by the scheduler once {@link #tick} reports completion. */
    public void finish(ServerLevel level) {
        NuclearBlastFreeze.thaw(level, id);
        logStats();
        // Old EntityNukeExplosionMK5 spawned EntityFalloutRain after the crater was complete.
        // The big nuke itself did NOT write chunk radiation; that was ExplosionNukeSmall. The
        // port's optional chunk field is now deposited by the rain, chunk by chunk, so the fog
        // and world destruction advance with the fallout blocks instead of all at once.
        // A crater=false blast (the nuclear creeper under mobGriefing=false) must not rewrite the
        // surface through the fallout pass either; the balefire always keeps its fallout.
        boolean aftermath = balefire || spec.crater();
        boolean handled = false;
        if (wantsFallout(spec, balefire) && aftermath) {
            for (ExplosionAftermath effect : ExplosionEngine.aftermaths()) {
                if (effect.onCraterComplete(level, center, spec.radius(), spec, balefire,
                        this.earlyFieldChunkRadius)) {
                    handled = true;
                }
            }
        }
        if (!handled && Config.explosionChunkFallout && wantsField(spec, balefire)
            && aftermath && !this.earlyFieldDone) {
            DefaultExplosionEngine.depositFallout(level, center, spec);
        }
        removeTickets(level);
        phase = Phase.DONE;
        ExplosionEngine.notifyFinished(level, center, spec, age);
    }

    /** Drop the blast without fallout (debug clear). */
    public void cancel(ServerLevel level) {
        NuclearBlastFreeze.thaw(level, id);
        removeTickets(level);
        if (ray != null) ray.cancel();
        phase = Phase.DONE;
    }

    public int blocksRemoved() {
        return ray == null ? 0 : ray.blocksRemoved();
    }

    public long blockReads() {
        return ray == null ? 0L : ray.blockReads();
    }

    public int age() {
        return age;
    }

    /** Per-blast benchmark line: everything the old crater cost, split by phase. */
    private void logStats() {
        if (ray == null) return;
        LOGGER.info(
            "[nuke] R={} rays={} chunks={} blocks={} collect={}t/{}ms (snap={}ms trace={}ms)"
                + " destroy={}t/{}ms max={}ms",
            length, ray.raysCollected(), ray.chunksProcessed(), ray.blocksRemoved(),
            ray.collectTicks(), ray.collectNanos() / 1_000_000L,
            ray.snapshotNanos() / 1_000_000L, ray.traceNanos() / 1_000_000L,
            ray.destroyTicks(), ray.destroyNanos() / 1_000_000L,
            ray.maxDestroyTickNanos() / 1_000_000L);

        long wall = startedNanos == 0L ? -1L
            : (System.nanoTime() - startedNanos) / 1_000_000L;
        LOGGER.info(
            "[nuke] profile mode={} R={} wall={}ms ticks={} firstBlock={}ms/{}t"
                + " collect={}ms destroy={}ms maxTick={}ms blocks={} reads={} {}",
            modeName(), length, wall, age, firstBlockMillis, firstBlockTick,
            ray.collectNanos() / 1_000_000L, ray.destroyNanos() / 1_000_000L,
            ray.maxDestroyTickNanos() / 1_000_000L, ray.blocksRemoved(), ray.blockReads(),
            ray.traceStats());
    }

    /**
     * Picks the collector. Nuclear blasts always use the old {@code ExplosionBalefire}
     * column/ring engine (the user's "ring scheme"); the configured ray modes still drive
     * non-nuclear scheduled blasts and the benchmark command.
     */
    private NukeRay createRay(ServerLevel level) {
        int x = center.getX();
        int y = center.getY();
        int z = center.getZ();
        // Separate returns: the dev verifier cannot infer a common type for reference-typed
        // switch/ternary arms (see the devmonitor VerifyError note).
        if (shapeMode == ShapeMode.COLUMN || (shapeMode == ShapeMode.AUTO && isNuclear())) {
            // Square spiral of vertical shafts, depth shrinking with distance; green flames for
            // the Balefire, vanilla fire for the other warheads.
            return new BalefireColumnRay(level, x, y, z, length, balefire, spec);
        }
        if (rayMode == RayMode.COLUMN) {
            return new ColumnNukeRay(level, x, y, z, strength, length);
        }
        if (rayMode == RayMode.SNAPSHOT) {
            return new SnapshotColumnRay(level, x, y, z, strength, length);
        }
        if (rayMode == RayMode.PARALLEL
            && rayCount <= LegacyNukeRayParallel.MAX_RAYS) {
            return new LegacyNukeRayParallel(level, x, y, z, strength, length);
        }
        if (rayMode == RayMode.PARALLEL) {
            // The full Tsar (R=500, ~7.9M rays) cannot afford the parallel collector's full-area
            // snapshots (~1 GB), so it keeps the old batched rays but streams the crater while
            // the spiral is still being traced (分析/439). Old MK5 removed nothing until every
            // ray was cached; that silent 6.5-minute phase is what this avoids.
            LOGGER.info(
                "[nuke] R={} rays={} above the parallel snapshot limit {}; streaming the crater"
                    + " with the batched rays",
                length, rayCount, LegacyNukeRayParallel.MAX_RAYS);
            return LegacyNukeRay.streaming(level, x, y, z, strength, length);
        }
        return new LegacyNukeRay(level, x, y, z, strength, length);
    }

    // --- phases ---------------------------------------------------------------

    /**
     * Clean sphere carve: every block within {@code length} of the centre becomes air, including
     * water/ice (i.e. the blast evaporates it). Blocks with blast resistance >= 200 (obsidian,
     * bedrock, reinforced blocks) are spared. Layers are visited from the blast plane outwards so
     * the crater is visible from the first tick, and the cursor is persisted across ticks/reloads.
     */
    private void breakSphere(ServerLevel level) {
        if (!this.spec.crater()) {
            this.phase = Phase.DONE;
            return;
        }

        long deadline = System.nanoTime() + Config.explosionMsPerTick * 1_000_000L;
        int radius = this.length;
        long radiusSq = (long) radius * radius;

        while (true) {
            if (this.sphereLayer > radius * 2) {
                this.phase = Phase.DONE;
                return;
            }

            int dy = sphereDy(this.sphereLayer);
            int y = this.center.getY() + dy;
            long distanceSq = (long) this.sphereX * this.sphereX
                + (long) this.sphereZ * this.sphereZ + (long) dy * dy;

            if (distanceSq <= radiusSq && !level.isOutsideBuildHeight(y)) {
                this.cursor.set(this.center.getX() + this.sphereX, y,
                    this.center.getZ() + this.sphereZ);

                if (!level.isLoaded(this.cursor)) {
                    this.stallChunkX = this.cursor.getX() >> 4;
                    this.stallChunkZ = this.cursor.getZ() >> 4;
                    this.stalledTicks++;
                    if (this.stalledTicks >= STALL_TICKS_BEFORE_LOAD) {
                        level.getChunk(this.stallChunkX, this.stallChunkZ);
                        this.stalledTicks = 0;
                    }
                    return;
                }
                this.stalledTicks = 0;

                BlockState state = level.getBlockState(this.cursor);
                boolean immune = state.getBlock()
                    instanceof com.fireflytech.core.api.explosion.IBlastImmune block
                    && block.immuneToBlast(level, this.cursor, state, this.spec);
                if (!immune && !state.isAir()
                    && state.getDestroySpeed(level, this.cursor) >= 0.0F
                    && state.getExplosionResistance(level, this.cursor, null) < 200.0F) {
                    BlockState converted = state.getBlock()
                        instanceof com.fireflytech.core.api.explosion.IBlastConversion conversion
                        ? conversion.blastResult(level, this.cursor, state, this.spec) : null;
                    // Water/ice is air now, i.e. evaporated. Flag 2 = clients only, no cascade.
                    level.setBlock(this.cursor,
                        converted != null ? converted : Blocks.AIR.defaultBlockState(), 2);
                }
            }

            advanceSphere(radius);
            if (System.nanoTime() >= deadline) return;
        }
    }

    /** Layer 0 is the blast plane, then -1, +1, -2, +2, ... */
    private static int sphereDy(int layer) {
        return (layer & 1) == 0 ? layer >> 1 : -((layer + 1) >> 1);
    }

    private void advanceSphere(int radius) {
        if (++this.sphereZ > radius) {
            this.sphereZ = -radius;
            if (++this.sphereX > radius) {
                this.sphereX = -radius;
                this.sphereLayer++;
            }
        }
    }

    // --- old ExplosionNukeGeneric.dealDamage / MK5 radiate ---------------------

    private void applyBlastDamage(ServerLevel level, double x, double y, double z) {
        NukeDamage.deal(level, x, y, z, length * 2.0D, spec.entityDamage());
    }

    private void airburstRadiation(ServerLevel level) {
        double range = length * 2.0D;
        double base = AIRBURST_RADIATION / (age * 5.0D + 1.0D);
        double x = center.getX() + 0.5D;
        double y = center.getY() + 0.5D;
        double z = center.getZ() + 0.5D;

        AABB box = new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity entity : entities) {
            if (!entity.isAlive()) continue;
            double ey = entity.getY() + entity.getEyeHeight();
            double dx = entity.getX() - x;
            double dy = ey - y;
            double dz = entity.getZ() - z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > range || distance < 1.0E-4D) continue;

            // Old MK5#radiate: sum the block resistance along the line and divide by len^2.
            double nx = dx / distance;
            double ny = dy / distance;
            double nz = dz / distance;
            float resistance = 0.0F;
            for (int i = 1; i < distance; i++) {
                cursor.set(net.minecraft.util.Mth.floor(x + nx * i),
                    net.minecraft.util.Mth.floor(y + ny * i),
                    net.minecraft.util.Mth.floor(z + nz * i));
                resistance += level.getBlockState(cursor)
                    .getExplosionResistance(level, cursor, null);
            }
            if (resistance < 1.0F) resistance = 1.0F;

            double amount = base / resistance / (distance * distance);
            RadiationExposure.contaminateBypass(entity, amount);
        }
    }

    // --- chunk tickets --------------------------------------------------------

    private void addTickets(ServerLevel level) {
        if (ticketsAdded) return;
        ticketsAdded = true;
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                level.getChunkSource().addRegionTicket(TICKET,
                    new ChunkPos(centerChunkX + dx, centerChunkZ + dz), 0, id);
            }
        }
    }

    private void removeTickets(ServerLevel level) {
        if (!ticketsAdded) return;
        ticketsAdded = false;
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                level.getChunkSource().removeRegionTicket(TICKET,
                    new ChunkPos(centerChunkX + dx, centerChunkZ + dz), 0, id);
            }
        }
    }

    // --- persistence ----------------------------------------------------------

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("id", id);
        tag.putInt("x", center.getX());
        tag.putInt("y", center.getY());
        tag.putInt("z", center.getZ());
        tag.putString("type", spec.type().name());
        tag.putFloat("radius", spec.radius());
        tag.putFloat("rayStrength", spec.rayStrength());
        tag.putBoolean("crater", spec.crater());
        tag.putBoolean("fire", spec.fire());
        tag.putFloat("radiation", spec.radiation());
        tag.putDouble("entityDamage", spec.entityDamage());
        tag.putBoolean("spawnCloud", spec.spawnCloud());
        if (spec.sound() != null) {
            tag.putString("sound", spec.sound().toString());
        }
        tag.putString("phase", phase.name());
        tag.putString("shapeMode", shapeMode.name());
        tag.putBoolean("spherical", this.spherical);
        tag.putBoolean("balefire", this.balefire);
        tag.putInt("sphereLayer", this.sphereLayer);
        tag.putInt("sphereX", this.sphereX);
        tag.putInt("sphereZ", this.sphereZ);
        tag.putInt("age", age);
        tag.putBoolean("earlyFieldDone", this.earlyFieldDone);
        tag.putInt("earlyFieldChunkRadius", this.earlyFieldChunkRadius);
        tag.putBoolean("shockwaveStarted", this.shockwaveStarted);
        tag.putBoolean("shockwaveDone", this.shockwaveDone);
        tag.putInt("shockwaveRadius", this.shockwaveRadius);
        tag.putInt("shockwaveX", this.shockwaveX);
        tag.putInt("shockwaveZ", this.shockwaveZ);
        return tag;
    }

    /** Restores a job state from a {@link #save()} tag (used by the generic scheduler). */
    @Override
    public void load(CompoundTag tag) {
        applyState(tag);
    }

    private void applyState(CompoundTag tag) {
        this.phase = phase(tag.getString("phase"));
        this.sphereLayer = tag.getInt("sphereLayer");
        this.sphereX = tag.getInt("sphereX");
        this.sphereZ = tag.getInt("sphereZ");
        this.age = tag.getInt("age");
        this.earlyFieldDone = tag.getBoolean("earlyFieldDone");
        this.earlyFieldChunkRadius = tag.getInt("earlyFieldChunkRadius");
        this.shockwaveStarted = tag.getBoolean("shockwaveStarted");
        this.shockwaveDone = tag.getBoolean("shockwaveDone");
        this.shockwaveRadius = tag.getInt("shockwaveRadius");
        this.shockwaveX = tag.getInt("shockwaveX");
        this.shockwaveZ = tag.getInt("shockwaveZ");
        // The ray cache is not saved (old MK5 lost its ray state on reload too); the first tick
        // after a reload rebuilds it against the current terrain.
        this.ray = null;
        // Tickets live only for this server session; tick() re-adds them after a reload.
        this.ticketsAdded = false;
    }

    /** Old flat-tag format, used to migrate pending blasts from before the shape registry. */
    public static ScheduledNukeExplosion fromTag(CompoundTag tag) {
        BlockPos center = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        ScheduledNukeExplosion blast = new ScheduledNukeExplosion(
            tag.getLong("id"), center, ExplosionSpec.load(tag), tag.getBoolean("spherical"),
            Config.explosionRayMode, tag.getBoolean("balefire"),
            shapeMode(tag.getString("shapeMode")));
        blast.applyState(tag);
        return blast;
    }

    private static ShapeMode shapeMode(String name) {
        for (ShapeMode mode : ShapeMode.values()) {
            if (mode.name().equals(name)) return mode;
        }
        return ShapeMode.AUTO;
    }

    private static Phase phase(String name) {
        for (Phase candidate : Phase.values()) {
            if (candidate.name().equals(name)) return candidate;
        }
        return Phase.BREAKING;
    }

    public long id() {
        return id;
    }

    public ExplosionSpec spec() {
        return spec;
    }

    public BlockPos center() {
        return center;
    }

    public boolean isSpherical() {
        return spherical;
    }

    public boolean isBalefire() {
        return balefire;
    }

    public boolean isDone() {
        return phase == Phase.DONE;
    }

    @Override
    public String toString() {
        return "ScheduledNukeExplosion{center=" + center + ", radius=" + length
            + ", rays=" + (ray == null ? 0 : ray.raysCollected()) + "/" + rayCount
            + ", phase=" + phase + "}";
    }
}
