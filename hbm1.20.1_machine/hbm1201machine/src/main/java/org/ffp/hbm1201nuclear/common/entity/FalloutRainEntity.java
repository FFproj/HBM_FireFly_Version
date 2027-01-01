package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import com.fireflytech.core.common.config.Config;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import org.ffp.hbm1201nuclear.common.world.FalloutBiomes;
import org.ffp.hbm1201nuclear.common.world.WinterQuench;
import org.ffp.hbm1201nuclear.common.world.FalloutStomp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Old {@code EntityFalloutRain}: after a nuke finishes it walks the surrounding chunks and runs the
 * community edition {@code stomp} on every column (see {@link FalloutStomp}) — sellafite rings by
 * distance and stone depth, waste conversions, ash layers and surface fires — while keeping the
 * chunks loaded. The pass also rewrites the crater biomes (see {@link FalloutBiomes}) and, when
 * finished, starts rain/thunder for large areas (community edition weather, see
 * {@link #applyFalloutWeather}).
 *
 * <p>Chunk pacing follows the old {@code BombConfig.fDelay} (4 ticks between batches) and the
 * shared {@code nuke.msPerTick} budget.</p>
 */
public class FalloutRainEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_SCALE =
        SynchedEntityData.defineId(FalloutRainEntity.class, EntityDataSerializers.INT);

    private static final TicketType<Long> TICKET =
        TicketType.create("hbm1201_fallout", Comparator.comparingLong(Long::longValue));
    /**
     * Region-ticket distance 2 → chunk level 31 (ENTITY_TICKING). Distance 0 gives level 33
     * (FULL: loaded, block updates, but the entity is never ticked), which is what stalled the
     * fallout entities in headless/away-from-player chunks.
     */
    private static final int ENTITY_TICKET_DISTANCE = 2;

    private final List<ChunkPos> chunks = new ArrayList<>();
    /** Old {@code fallingRadius}: the blast radius + 4, the collapse range for {@code letFall}. */
    private int craterRadius;
    /** The underground sphere pass must finish before the rain starts (community edition order). */
    private int waitForEntityId;
    private int chunkIndex;
    /** Old explosion radiation strength/radius for the per-chunk field deposit. */
    private float falloutAmount;
    private int falloutRadius;
    /**
     * Inner chunk square already covered by {@code FalloutField} at detonation. The rain skips
     * it so the field is not added twice; 0 means deposit the whole ring.
     */
    private int fieldInnerRadiusChunks;
    private int tickDelay;
    private int age;
    /** Grace ticks after the last chunk so the ash rain stays visible for a moment. */
    private int doneTicks;
    private boolean started;
    private final java.util.Set<ChunkPos> ticketed = new java.util.HashSet<>();

    public FalloutRainEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** Ring scheme: a circle of 1.25R (times {@code nuke.falloutRange}%) around the blast. */
    public static FalloutRainEntity spawnFor(ServerLevel level, BlockPos center, float radius) {
        return spawnFor(level, center, radius, 0.0F);
    }

    /**
     * Same, but the rain also deposits the chunk radiation field chunk by chunk as it converts
     * them, so the fog/world-destruction pass follows the same order as the fallout blocks
     * instead of the whole field appearing at once before the rain has done anything.
     */
    public static FalloutRainEntity spawnFor(ServerLevel level, BlockPos center, float radius,
                                             float radiation) {
        if (!NuclearConfig.falloutRain || Config.explosionFalloutRange <= 0) return null;
        int scale = falloutScale(radius);
        if (scale < 8) return null;

        FalloutUnderGroundEntity underground = null;
        if (NuclearConfig.falloutUnderground) {
            int underScale = (int) (radius * Config.explosionFalloutRange / 100.0D);
            if (underScale >= 4) {
                underground = FalloutUnderGroundEntity.spawn(level, center, underScale);
            }
        }
        int waitFor = underground == null ? 0 : underground.getId();

        // Old doFillCraterWithWater: only when the blast site is wet, after the sphere pass.
        FalloutDryingEntity fill = null;
        if (Config.explosionFalloutWater && FalloutDryingEntity.isWet(level, center, radius)) {
            fill = FalloutDryingEntity.spawnFill(level, center, (int) (radius + 18.0F));
            fill.setWaitForEntityId(waitFor);
            waitFor = fill.getId();
        }

        FalloutRainEntity rain = spawn(level, center, scale, (int) (radius + 4.0F), waitFor);
        // The field covers the whole fallout area (2.5R by default), not just the crater:
        // otherwise the fog/radiation stops well inside the ash/sellafite/biome ring.
        rain.setFalloutRadiation(radiation, scale);
        if (underground != null) {
            underground.setRainId(rain.getId());
        }
        return rain;
    }

    /**
     * The ring scheme (2026-11-17): the pollution/biome ring is centred on the explosion and its
     * outer radius is 1.25× the blast radius. {@code nuke.falloutRange} is a percentage of that
     * 1.25R ring (100 = exactly 125%, 200 = the old 2.5R default).
     *
     * <p>The same value drives the fallout block conversion, the crater biomes and the chunk
     * radiation field, so the polluted biome, the ash/sellafite ring and the fog share one centre
     * and one radius.</p>
     */
    public static int falloutScale(float radius) {
        return (int) Math.ceil(radius * 1.25D * Config.explosionFalloutRange / 100.0D);
    }

    /** Radiation strength/radius used for the per-chunk field deposit. */
    public void setFalloutRadiation(float amount, int radius) {
        this.falloutAmount = amount;
        this.falloutRadius = radius;
    }

    /** Chunk square already covered by the detonation-time field; skipped by the rain. */
    public void setFieldInnerRadiusChunks(int fieldInnerRadiusChunks) {
        this.fieldInnerRadiusChunks = Math.max(0, fieldInnerRadiusChunks);
    }

    public static FalloutRainEntity spawn(ServerLevel level, BlockPos center, int scale) {
        return spawn(level, center, scale, scale);
    }

    public static FalloutRainEntity spawn(ServerLevel level, BlockPos center, int scale,
                                          int craterRadius) {
        return spawn(level, center, scale, craterRadius, 0);
    }

    public static FalloutRainEntity spawn(ServerLevel level, BlockPos center, int scale,
                                          int craterRadius, int waitForEntityId) {
        FalloutRainEntity entity = new FalloutRainEntity(ModEntities.FALLOUT_RAIN.get(), level);
        entity.setScale(Math.max(1, scale));
        entity.setCraterRadius(craterRadius);
        entity.waitForEntityId = waitForEntityId;
        entity.moveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
            0.0F, 0.0F);
        level.addFreshEntity(entity);
        // Ticket at spawn, not on the first tick: a chunk that is only loaded (not entity-ticking)
        // never ticks this entity, so the tick-time ticket would be a chicken-and-egg problem.
        entity.start(level);
        return entity;
    }

    /** Gathers the chunk list and its tickets immediately so the rain can start ticking. */
    public void start(ServerLevel level) {
        if (this.started) return;
        gatherChunks();
        updateTickets(level, new ChunkPos(this.blockPosition()));
        this.started = true;
    }

    public void setScale(int scale) {
        this.entityData.set(DATA_SCALE, scale);
    }

    public int getScale() {
        return Math.max(1, this.entityData.get(DATA_SCALE));
    }

    public void setCraterRadius(int craterRadius) {
        this.craterRadius = craterRadius;
    }

    public int getCraterRadius() {
        return this.craterRadius;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1);
    }

    /** See {@link FalloutUnderGroundEntity#isAlwaysTicking()}: logic entities tick unconditionally. */
    @Override
    public boolean isAlwaysTicking() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (!(this.level() instanceof ServerLevel level)) return;

        this.age++;
        if (this.age > 20 * 60 * 20) {
            discard();
            return;
        }

        if (this.waitForEntityId != 0) {
            Entity waiting = level.getEntity(this.waitForEntityId);
            if (waiting != null && waiting.isAlive()) return;
            this.waitForEntityId = 0;
        }

        if (!this.started) {
            gatherChunks();
            updateTickets(level, new ChunkPos(this.blockPosition()));
            this.started = true;
        }

        if (this.tickDelay > 0) {
            this.tickDelay--;
            return;
        }
        this.tickDelay = Math.max(1, NuclearConfig.falloutDelay);

        long deadline = System.nanoTime() + Config.explosionMsPerTick * 1_000_000L;
        while (this.chunkIndex < this.chunks.size() && System.nanoTime() < deadline) {
            ChunkPos current = this.chunks.get(this.chunkIndex++);
            updateTickets(level, current);
            processChunk(level, current);
        }

        if (this.chunkIndex >= this.chunks.size()) {
            if (++this.doneTicks > 100) {
                applyFalloutWeather(level);
                discard();
            }
        }
    }

    /**
     * Community edition {@code EntityFalloutRain}: once the pass is done, a large fallout area
     * turns the sky overcast. {@code (doFallout && scale > 160) || scale > 200} starts a
     * thunderstorm; {@code (doFallout && scale > 80) || scale > 100} rain only. The port always
     * runs with {@code doFallout}, so the first half of each condition is used.
     */
    private void applyFalloutWeather(ServerLevel level) {
        applyWeather(level, getScale());
    }

    /** Testable weather trigger: {@code scale > 160} thunder, {@code scale > 80} rain. */
    public static void applyWeather(ServerLevel level, int scale) {
        if (!NuclearConfig.falloutWeather || NuclearConfig.falloutWeatherTicks <= 0) return;
        int duration = NuclearConfig.falloutWeatherTicks;
        if (scale > 160) {
            level.setWeatherParameters(6000, duration, true, true);
        } else if (scale > 80) {
            level.setWeatherParameters(6000, duration, true, false);
        }
    }

    /** Old gatherChunks: all chunks whose centre lies inside the fallout radius, nearest first. */
    private void gatherChunks() {
        int scale = getScale();
        int chunkRadius = Math.max(1, (scale >> 4) + 1);
        int centerChunkX = blockPosition().getX() >> 4;
        int centerChunkZ = blockPosition().getZ() >> 4;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunkX + dx;
                int cz = centerChunkZ + dz;
                double chunkX = (cx << 4) + 8.0D;
                double chunkZ = (cz << 4) + 8.0D;
                double distance = Math.hypot(chunkX - getX(), chunkZ - getZ());
                if (distance <= scale + 11.0D) {
                    this.chunks.add(new ChunkPos(cx, cz));
                }
            }
        }
        this.chunks.sort(Comparator.comparingDouble(chunk -> {
            double x = (chunk.x << 4) + 8.0D;
            double z = (chunk.z << 4) + 8.0D;
            return Math.hypot(x - getX(), z - getZ());
        }));
    }

    private void processChunk(ServerLevel level, ChunkPos chunk) {
        int scale = getScale();
        net.minecraft.world.level.chunk.LevelChunk levelChunk =
            level.getChunk(chunk.x, chunk.z); // ticket-loaded; getHeight needs it
        depositChunkRadiation(level, chunk);
        java.util.Set<ChunkPos> biomeChunks = new java.util.HashSet<>();

        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                double dx = x + 0.5D - getX();
                double dz = z + 0.5D - getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > scale) continue;
                FalloutStomp.stompColumn(level, x, z, distance, scale, getCraterRadius());
            }
        }

        // Biomes are 4x4 cells and BiomeManager fuzzes across neighbours, so pick the band per
        // cell centre instead of rewriting the single block-cell under each column.
        if (NuclearConfig.craterBiomes) {
            boolean winterPromoted = false;
            for (int cx = 0; cx < 4; cx++) {
                for (int cz = 0; cz < 4; cz++) {
                    double dx = chunk.getMinBlockX() + cx * 4 + 2.5D - getX();
                    double dz = chunk.getMinBlockZ() + cz * 4 + 2.5D - getZ();
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance > scale) continue;
                    winterPromoted |= FalloutBiomes.applyCell(level, levelChunk, cx, cz,
                        distance * 100.0D / scale, scale, biomeChunks);
                }
            }
            // Second detonation on wasteland: put out the fires and slake every molten block.
            if (winterPromoted) {
                WinterQuench.quenchChunk(level, levelChunk);
            }
        }

        // 1.20 clients keep their own biome palette; resend the modified chunks once.
        if (!biomeChunks.isEmpty()) {
            java.util.List<net.minecraft.world.level.chunk.ChunkAccess> chunks =
                new java.util.ArrayList<>(biomeChunks.size());
            for (ChunkPos pos : biomeChunks) {
                chunks.add(level.getChunk(pos.x, pos.z));
            }
            level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
        }
    }

    /**
     * Keeps a small 3×3 entity-ticking window around the chunk being processed (old
     * ForgeChunkManager forced the neighbourhood only; ticket every fallout chunk would stall
     * the chunk-status pipeline for seconds at large radii).
     */
    /**
     * Old fallout deposition, one chunk at a time, so the field/fog/world-destruction pass
     * advances together with the block conversion instead of appearing all at once.
     */
    private void depositChunkRadiation(ServerLevel level, ChunkPos chunk) {
        if (!Config.explosionChunkFallout || this.falloutAmount <= 0.0F
            || this.falloutRadius <= 0) {
            return;
        }
        int chunkRadius = Math.max(1, Math.round(this.falloutRadius / 16.0F));
        ChunkPos center = new ChunkPos(this.blockPosition());
        int manhattan = Math.abs(chunk.x - center.x) + Math.abs(chunk.z - center.z);
        if (manhattan > chunkRadius + 1) return;
        if (this.fieldInnerRadiusChunks > 0 && manhattan <= this.fieldInnerRadiusChunks) {
            // Already covered by FalloutField at detonation; adding again would double the dose.
            return;
        }
        double falloff = 1.0D - (double) manhattan / (chunkRadius + 2.0D);
        double amount = this.falloutAmount * falloff;
        if (amount <= 0.0D) return;
        BlockPos target = new BlockPos(chunk.getMinBlockX() + 8,
            this.blockPosition().getY(), chunk.getMinBlockZ() + 8);
        com.fireflytech.core.api.radiation.RadiationSystem.pulse(level, target, amount);
    }

    private void updateTickets(ServerLevel level, ChunkPos center) {
        long id = this.getId();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos chunk = new ChunkPos(center.x + dx, center.z + dz);
                if (this.ticketed.add(chunk)) {
                    level.getChunkSource().addRegionTicket(TICKET, chunk,
                        ENTITY_TICKET_DISTANCE, id);
                }
            }
        }
        java.util.Iterator<ChunkPos> iterator = this.ticketed.iterator();
        while (iterator.hasNext()) {
            ChunkPos chunk = iterator.next();
            if (Math.abs(chunk.x - center.x) > 3 || Math.abs(chunk.z - center.z) > 3) {
                level.getChunkSource().removeRegionTicket(TICKET, chunk,
                    ENTITY_TICKET_DISTANCE, id);
                iterator.remove();
            }
        }
    }

    private void removeTickets(ServerLevel level) {
        long id = this.getId();
        for (ChunkPos chunk : this.ticketed) {
            level.getChunkSource().removeRegionTicket(TICKET, chunk,
                ENTITY_TICKET_DISTANCE, id);
        }
        this.ticketed.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel level) {
            removeTickets(level);
        }
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setScale(tag.getInt("scale"));
        this.craterRadius = tag.getInt("craterRadius");
        this.falloutAmount = tag.getFloat("falloutAmount");
        this.falloutRadius = tag.getInt("falloutRadius");
        this.fieldInnerRadiusChunks = tag.getInt("fieldInnerRadiusChunks");
        this.waitForEntityId = tag.getInt("waitForEntityId");
        this.chunkIndex = tag.getInt("chunkIndex");
        this.tickDelay = tag.getInt("tickDelay");
        this.age = tag.getInt("age");
        this.doneTicks = tag.getInt("doneTicks");
        this.started = tag.getBoolean("started");
        this.ticketed.clear();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("scale", getScale());
        tag.putInt("craterRadius", this.craterRadius);
        tag.putFloat("falloutAmount", this.falloutAmount);
        tag.putInt("falloutRadius", this.falloutRadius);
        tag.putInt("fieldInnerRadiusChunks", this.fieldInnerRadiusChunks);
        tag.putInt("waitForEntityId", this.waitForEntityId);
        tag.putInt("chunkIndex", this.chunkIndex);
        tag.putInt("tickDelay", this.tickDelay);
        tag.putInt("age", this.age);
        tag.putInt("doneTicks", this.doneTicks);
        tag.putBoolean("started", this.started);
    }
}
