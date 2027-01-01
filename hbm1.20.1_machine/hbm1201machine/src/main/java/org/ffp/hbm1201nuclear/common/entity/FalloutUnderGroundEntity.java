package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;
import org.ffp.hbm1201nuclear.common.init.ModEntities;
import com.fireflytech.core.common.radiation.RadiationExposure;
import org.ffp.hbm1201nuclear.common.world.FalloutRules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Community edition {@code EntityFalloutUnderGround}: before the fallout rain starts, paint the
 * inner shell of the blast with sellafite.
 *
 * <p>Each tick it walks up to 1024 rays of a Fibonacci sphere (old {@code BombConfig.mk4}) from the
 * centre outwards; the first non-air block on a ray is converted by the ray length:</p>
 * <ul>
 *   <li>{@code l > 0.75 R} → slaked, {@code > 0.6} → {@code _0}, {@code > 0.4} → {@code _1},
 *       {@code > 0.3} → {@code _2}, {@code > 0.2} → {@code _3}, {@code > 0.1} → {@code _4},
 *       otherwise {@code core};</li>
 *   <li>leaves, plants, grass/dirt, snow, sand, logs/planks are wasted the same way as the
 *       fallout pass;</li>
 *   <li>every tick the old {@code ContaminationUtil.radiate} sphere is re-applied to living
 *       entities ({@code R² / resistance / distance²}).</li>
 * </ul>
 */
public class FalloutUnderGroundEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_SCALE =
        SynchedEntityData.defineId(FalloutUnderGroundEntity.class, EntityDataSerializers.INT);

    /** Old {@code BombConfig.mk4}: rays processed per tick. */
    private static final int RAYS_PER_TICK = 1024;
    private static final double PHI = Math.PI * (3.0D - Math.sqrt(5.0D));

    private static final TicketType<Long> TICKET =
        TicketType.create("hbm1201_fallout_underground", Comparator.comparingLong(Long::longValue));
    /** Distance 2 → chunk level 31 (ENTITY_TICKING); distance 0 only loads (level 33). */
    private static final int ENTITY_TICKET_DISTANCE = 2;

    private final List<ChunkPos> chunks = new ArrayList<>();
    private int currentSample;
    private int maxSamples;
    /** Fallout rain waiting for this pass to finish ({@code 0} = none). */
    private int rainId;
    private boolean ticketsAdded;

    public FalloutUnderGroundEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static FalloutUnderGroundEntity spawn(ServerLevel level, BlockPos center, int radius) {
        FalloutUnderGroundEntity entity =
            new FalloutUnderGroundEntity(ModEntities.FALLOUT_UNDERGROUND.get(), level);
        entity.setScale(radius);
        entity.moveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
            0.0F, 0.0F);
        level.addFreshEntity(entity);
        // Ticket at spawn, not on the first tick: a chunk that is only loaded (not entity-ticking)
        // never ticks this entity, so the tick-time ticket would be a chicken-and-egg problem.
        entity.addTickets(level, radius);
        return entity;
    }

    public void setScale(int scale) {
        int radius = Math.max(1, scale);
        this.entityData.set(DATA_SCALE, radius);
        this.maxSamples = (int) (Math.PI * radius * radius);
        this.currentSample = 0;
    }

    public int getScale() {
        return Math.max(1, this.entityData.get(DATA_SCALE));
    }

    /** The fallout rain that should start once this pass is done ({@code 0} = none). */
    public void setRainId(int rainId) {
        this.rainId = rainId;
    }

    public int getRainId() {
        return this.rainId;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1);
    }

    /**
     * These logic entities must tick every tick even when their chunk only just became
     * entity-ticking (a freshly created entity section may still carry the old status, which
     * leaves the entity tracked but never ticked).
     */
    @Override
    public boolean isAlwaysTicking() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (!(this.level() instanceof ServerLevel level)) return;

        int radius = getScale();
        if (!this.ticketsAdded) {
            addTickets(level, radius);
        }
        radiate(level, radius);

        int processed = 0;
        while (this.currentSample < this.maxSamples && processed < RAYS_PER_TICK) {
            int sample = this.currentSample++;
            double fy = this.maxSamples <= 1 ? 0.0D
                : 2.0D * sample / (this.maxSamples - 1.0D) - 1.0D;
            double fr = Math.sqrt(Math.max(0.0D, 1.0D - fy * fy));
            double theta = PHI * sample;
            stompRay(level, Math.cos(theta) * fr, fy, Math.sin(theta) * fr, radius);
            processed++;
        }

        if (this.currentSample >= this.maxSamples) {
            discard();
        }
    }

    /** Old {@code stompRadRay}: walk the ray and convert the first block it meets. */
    private void stompRay(ServerLevel level, double dx, double dy, double dz, int radius) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int l = 0; l < radius; l++) {
            pos.set(Mth.floor(this.getX() + dx * l), Mth.floor(this.getY() + dy * l),
                Mth.floor(this.getZ() + dz * l));
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            convert(level, pos, state, l, radius);
            return;
        }
    }

    /** Old sellafite chain, keyed by the distance from the blast centre. */
    public static Block bandFor(double l, int radius) {
        double s1 = 0.75D * radius;
        double s2 = 0.6D * radius;
        double s3 = 0.4D * radius;
        double s4 = 0.3D * radius;
        double s5 = 0.2D * radius;
        double s6 = 0.1D * radius;
        if (l > s1) return ModBlocks.SELLAFIELD_SLAKED.get();
        if (l > s2) return ModBlocks.SELLAFIELD_0.get();
        if (l > s3) return ModBlocks.SELLAFIELD_1.get();
        if (l > s4) return ModBlocks.SELLAFIELD_2.get();
        if (l > s5) return ModBlocks.SELLAFIELD_3.get();
        if (l > s6) return ModBlocks.SELLAFIELD_4.get();
        return ModBlocks.SELLAFIELD_CORE.get();
    }

    private void convert(ServerLevel level, BlockPos pos, BlockState state, int l, int radius) {
        Block block = state.getBlock();

        Block bedrock = FalloutRules.bedrockTarget(state);
        if (bedrock != null) {
            set(level, pos, bedrock);
            return;
        }
        Block oreTarget = FalloutRules.oreTarget(state, level.random);
        if (oreTarget != null) {
            set(level, pos, oreTarget);
            return;
        }

        Block transition = FalloutRules.transitionStone(state, l, radius);
        if (transition != null) {
            set(level, pos, transition);
            return;
        }
        if (FalloutRules.isRockLike(state)) {
            level.setBlock(pos, bandFor(l, radius).defaultBlockState(), 2);
            return;
        }

        if (state.is(BlockTags.LEAVES)) {
            if (l > 0.75D * radius) {
                set(level, pos, ModBlocks.WASTE_LEAVES.get());
            } else {
                level.removeBlock(pos, false);
            }
            return;
        }
        if (block instanceof BushBlock) {
            level.removeBlock(pos, false);
            return;
        }
        if (state.is(Blocks.VINE)) {
            level.removeBlock(pos, false);
            return;
        }

        if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT || block == Blocks.COARSE_DIRT
            || block == Blocks.ROOTED_DIRT || block == Blocks.DIRT_PATH
            || block == Blocks.FARMLAND) {
            set(level, pos, ModBlocks.WASTE_EARTH.get());
        } else if (block == Blocks.MYCELIUM || block == Blocks.PODZOL) {
            set(level, pos, ModBlocks.WASTE_MYCELIUM.get());
        } else if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            Block sand = FalloutRules.sandTarget(state, l, radius, level.random);
            if (sand != null) set(level, pos, sand);
        } else if (block == Blocks.CLAY) {
            set(level, pos, Blocks.TERRACOTTA);
        } else if (FalloutRules.snowIceTarget(state) != null) {
            set(level, pos, FalloutRules.snowIceTarget(state));
        } else if (state.is(BlockTags.LOGS)) {
            BlockState waste = ModBlocks.WASTE_LOG.get().defaultBlockState();
            if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                waste = waste.setValue(RotatedPillarBlock.AXIS,
                    state.getValue(RotatedPillarBlock.AXIS));
            }
            level.setBlock(pos, waste, 2);
        } else if (state.is(BlockTags.PLANKS)) {
            set(level, pos, ModBlocks.WASTE_PLANKS.get());
        } else if (l <= 0.1D * radius && isOre(state)) {
            set(level, pos, ModBlocks.SELLAFIELD_1.get());
        }
    }

    private static boolean isOre(BlockState state) {
        if (state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)) {
            return true;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null) return false;
        String path = id.getPath();
        return path.startsWith("ore_") || path.endsWith("_ore");
    }

    /** Old {@code ContaminationUtil.radiate}: R² / resistance / distance² for every living entity. */
    private void radiate(ServerLevel level, int radius) {
        double r = radius;
        double amount = r * r;
        AABB box = new AABB(this.getX() - r, this.getY() - r, this.getZ() - r,
            this.getX() + r, this.getY() + r, this.getZ() + r);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            double dx = entity.getX() - this.getX();
            double dy = entity.getEyeY() - this.getY();
            double dz = entity.getZ() - this.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance <= 0.0D || distance >= r) continue;
            double resistance = lineResistance(level, dx / distance, dy / distance,
                dz / distance, distance);
            if (resistance < 1.0D) resistance = 1.0D;
            RadiationExposure.contaminate(entity, amount / resistance / (distance * distance));
        }
    }

    private double lineResistance(ServerLevel level, double dx, double dy, double dz,
                                  double distance) {
        double resistance = 1.0D;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int l = 1; l < distance; l++) {
            pos.set(Mth.floor(this.getX() + dx * l), Mth.floor(this.getY() + dy * l),
                Mth.floor(this.getZ() + dz * l));
            resistance += level.getBlockState(pos).getDestroySpeed(level, pos);
        }
        return resistance;
    }

    private void addTickets(ServerLevel level, int radius) {
        if (this.ticketsAdded) return;
        this.ticketsAdded = true;
        // Old ForgeChunkManager forced the entity neighbourhood only; the rest of the sphere is
        // loaded on demand by the ray reads.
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

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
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
        this.currentSample = tag.getInt("currentSample");
        this.rainId = tag.getInt("rainId");
        this.ticketsAdded = false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("scale", getScale());
        tag.putInt("currentSample", this.currentSample);
        tag.putInt("rainId", this.rainId);
    }
}
