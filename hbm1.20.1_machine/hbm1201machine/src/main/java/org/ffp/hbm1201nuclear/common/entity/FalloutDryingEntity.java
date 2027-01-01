package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import com.fireflytech.core.common.config.Config;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Community edition {@code EntityDrying}: the water pass around a nuke.
 *
 * <p>Two modes share the same column walker (about 1024 columns per tick):</p>
 * <ul>
 *   <li>{@code dryingmode = true} — remove every water/flowing-water block in the column, the old
 *       {@code doEvaporateWater} pre-pass;</li>
 *   <li>{@code dryingmode = false} — fill air below the configured water level with still water,
 *       the old {@code doFillCraterWithWater} pass ({@code radius + 18}).</li>
 * </ul>
 *
 * <p>The fill pass waits for the underground fallout sphere to finish, and the fallout rain waits
 * for the fill pass, matching the community edition MK4 order.</p>
 */
public class FalloutDryingEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_SCALE =
        SynchedEntityData.defineId(FalloutDryingEntity.class, EntityDataSerializers.INT);

    private static final int SPEED = 1024;

    private static final TicketType<Long> TICKET =
        TicketType.create("hbm1201_fallout_drying", Comparator.comparingLong(Long::longValue));
    /** Distance 2 → chunk level 31 (ENTITY_TICKING); distance 0 only loads (level 33). */
    private static final int ENTITY_TICKET_DISTANCE = 2;

    private final List<ChunkPos> chunks = new ArrayList<>();
    /** Old flag: true removes water, false fills the crater. */
    private boolean dryingmode = true;
    private int maxArea = 1;
    private int areaProcessed;
    private int xlast;
    private int waterLevel;
    private boolean waterLevelSet;
    private int waitForEntityId;
    private boolean ticketsAdded;

    public FalloutDryingEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** Old {@code doEvaporateWater} pre-pass, {@code radius + 16}. */
    public static FalloutDryingEntity spawnEvaporate(ServerLevel level, BlockPos center, int radius) {
        return spawn(level, center, radius, true);
    }

    /** Old {@code doFillCraterWithWater} pass, {@code radius + 18}. */
    public static FalloutDryingEntity spawnFill(ServerLevel level, BlockPos center, int radius) {
        return spawn(level, center, radius, false);
    }

    public static FalloutDryingEntity spawn(ServerLevel level, BlockPos center, int radius,
                                            boolean dryingmode) {
        FalloutDryingEntity entity = new FalloutDryingEntity(ModEntities.FALLOUT_DRYING.get(), level);
        entity.dryingmode = dryingmode;
        entity.setScale(radius);
        entity.moveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
            0.0F, 0.0F);
        level.addFreshEntity(entity);
        // Ticket at spawn so the entity starts ticking even if only its chunk is loaded.
        entity.addTickets(level, radius);
        return entity;
    }

    public void setScale(int scale) {
        int radius = Math.max(1, scale);
        this.entityData.set(DATA_SCALE, radius);
        this.maxArea = radius * radius * 8;
        this.xlast = -radius;
    }

    public int getScale() {
        return Math.max(1, this.entityData.get(DATA_SCALE));
    }

    public void setWaitForEntityId(int waitForEntityId) {
        this.waitForEntityId = waitForEntityId;
    }

    /** Test/override hook; 0 means the dimension sea level. */
    public void setWaterLevel(int waterLevel) {
        this.waterLevel = waterLevel;
        this.waterLevelSet = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (!(this.level() instanceof ServerLevel level)) return;

        if (this.waitForEntityId != 0) {
            Entity waiting = level.getEntity(this.waitForEntityId);
            if (waiting != null && waiting.isAlive()) return;
            this.waitForEntityId = 0;
        }
        if (!this.waterLevelSet) {
            this.waterLevel = resolveWaterLevel(level);
            this.waterLevelSet = true;
        }

        int radius = getScale();
        if (!this.ticketsAdded) {
            addTickets(level, radius);
        }

        int counter = 0;
        if (this.areaProcessed < this.maxArea && this.xlast < radius) {
            int centerX = this.blockPosition().getX();
            int centerZ = this.blockPosition().getZ();
            for (int x = centerX + this.xlast; x <= centerX + radius; x++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    if (counter > SPEED) return;
                    dry(level, x, z);
                    this.areaProcessed++;
                    counter++;
                }
                this.xlast++;
            }
        } else {
            discard();
        }
    }

    /** Old per-column {@code dry}. */
    private void dry(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minY = level.getMinBuildHeight() + 2;
        if (this.dryingmode) {
            // The old pass scanned the whole build height. Start at the surface instead: water
            // cannot exist above it, and a radius-516 Tsar pass saves ~250M block reads. The
            // blast area is frozen (NuclearBlastFreeze), so nothing above can flow down.
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            for (int y = top; y > minY; y--) {
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.is(Blocks.WATER)
                    || state.getFluidState().getType() == Fluids.WATER
                    || state.getFluidState().getType() == Fluids.FLOWING_WATER) {
                    // Old setBlockToAir: removeBlock would keep the fluid (createLegacyBlock).
                    // Flag 2: do not notify neighbours; the freeze box suppresses them and a
                    // quiet write keeps the surrounding ocean from scheduling a new flow.
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        } else if (Config.explosionFalloutWater && this.waterLevel > 1) {
            for (int y = this.waterLevel - 1; y > minY; y--) {
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) {
                    level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
                } else if (state.getFluidState().getType() == Fluids.FLOWING_WATER) {
                    level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
                }
            }
        }
    }

    private static int resolveWaterLevel(ServerLevel level) {
        int config = NuclearConfig.falloutWaterLevel;
        if (config == 0) return level.getSeaLevel();
        if (config < 0 && config > -level.getSeaLevel()) return level.getSeaLevel() + config;
        return config;
    }

    /** Old MK4 {@code isWet}: ocean, river or beach biomes, else a nearby water scan. */
    public static boolean isWet(ServerLevel level, BlockPos center, float radius) {
        var biome = level.getBiome(center);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN)
            || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)) {
            return true;
        }
        int range = Math.min(16, Math.max(4, (int) radius));
        int y0 = center.getY() - 8;
        int y1 = center.getY() + 8;
        for (int dx = -range; dx <= range; dx += 2) {
            for (int dz = -range; dz <= range; dz += 2) {
                for (int y = y0; y <= y1; y += 4) {
                    if (level.getFluidState(center.offset(dx, y - center.getY(), dz))
                        .is(Fluids.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void addTickets(ServerLevel level, int radius) {
        if (this.ticketsAdded) return;
        this.ticketsAdded = true;
        // Old ForgeChunkManager forced the entity neighbourhood only; the processed columns load
        // the rest of the area on demand.
        int centerX = this.blockPosition().getX() >> 4;
        int centerZ = this.blockPosition().getZ() >> 4;
        long id = this.getId();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos chunk = new ChunkPos(centerX + dx, centerZ + dz);
                this.chunks.add(chunk);
                level.getChunkSource().addRegionTicket(TICKET, chunk, ENTITY_TICKET_DISTANCE, id);
            }
        }
    }

    private void removeTickets(ServerLevel level) {
        if (!this.ticketsAdded) return;
        this.ticketsAdded = false;
        long id = this.getId();
        for (ChunkPos chunk : this.chunks) {
            level.getChunkSource().removeRegionTicket(TICKET, chunk, ENTITY_TICKET_DISTANCE, id);
        }
        this.chunks.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel level) {
            removeTickets(level);
        }
        super.remove(reason);
    }

    /** See {@link FalloutUnderGroundEntity#isAlwaysTicking()}: logic entities tick unconditionally. */
    @Override
    public boolean isAlwaysTicking() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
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
        this.dryingmode = tag.getBoolean("dryingmode");
        this.maxArea = tag.getInt("maxArea");
        this.areaProcessed = tag.getInt("areaProcessed");
        this.xlast = tag.getInt("xlast");
        this.waterLevel = tag.getInt("waterLevel");
        this.waterLevelSet = tag.getBoolean("waterLevelSet");
        this.waitForEntityId = tag.getInt("waitForEntityId");
        this.ticketsAdded = false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("scale", getScale());
        tag.putBoolean("dryingmode", this.dryingmode);
        tag.putInt("maxArea", this.maxArea);
        tag.putInt("areaProcessed", this.areaProcessed);
        tag.putInt("xlast", this.xlast);
        tag.putInt("waterLevel", this.waterLevel);
        tag.putBoolean("waterLevelSet", this.waterLevelSet);
        tag.putInt("waitForEntityId", this.waitForEntityId);
    }
}
