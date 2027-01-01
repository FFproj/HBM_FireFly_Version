package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

import java.util.ArrayList;
import java.util.List;

/**
 * Hamster Reloaded's {@code EntityNukeCloudSmall}: the community edition's mushroom cloud.
 *
 * <p>The cloud is a ring of ground-hugging billboards plus a model mushroom (see the renderer).
 * The entity itself only spawns cloudlet positions and owns the lifetime; every client simulates
 * its own cloudlets with its own random, so the network cost is just the age/scale/type fields —
 * exactly how the 1.12.2 entity worked (only {@code AGE/MAXAGE/SCALE/TYPE} were synced).</p>
 *
 * <p>Parameters from HR 1.6.4:</p>
 * <ul>
 *   <li>{@code maxAge = max(600, 0.25 * (radius + 16)^2)} ticks;</li>
 *   <li>while {@code age < 200}: {@code age * 3} cloudlets per tick on a ring of radius
 *       {@code age * 2}, with the Y taken from the terrain height at their (x,z);</li>
 *   <li>each cloudlet lives {@link #CLOUDLET_LIFE} ticks;</li>
 *   <li>{@code TYPE 1} is the Balefire variant (green textures/tint in the renderer).</li>
 * </ul>
 */
public class NukeCloudMk4Entity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_AGE =
        SynchedEntityData.defineId(NukeCloudMk4Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MAX_AGE =
        SynchedEntityData.defineId(NukeCloudMk4Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
        SynchedEntityData.defineId(NukeCloudMk4Entity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_TYPE =
        SynchedEntityData.defineId(NukeCloudMk4Entity.class, EntityDataSerializers.BYTE);

    /** Old {@code EntityNukeCloudSmall.cloudletLife}. */
    public static final int CLOUDLET_LIFE = 50;
    /** Old: cloudlets stop spawning once the cloud is this old. */
    private static final int SPAWN_END_AGE = 200;

    /** One billboard, positioned relative to the entity. */
    public record Cloudlet(double x, double y, double z, int age) {}

    /** Client-side only: this client's cloudlets. */
    public final List<Cloudlet> cloudlets = new ArrayList<>();

    private int age;

    public NukeCloudMk4Entity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /**
     * @param type 0 = standard, 1 = Balefire (green)
     */
    public static NukeCloudMk4Entity spawn(ServerLevel level, double x, double y, double z,
                                           float radius, int type) {
        NukeCloudMk4Entity entity =
            new NukeCloudMk4Entity(ModEntities.NUKE_CLOUD_MK4.get(), level);
        // Old formula: 0.25*(R+16)^2, i.e. 14.7 minutes at R=250. Capped by nuke.cloudLifetime
        // so the cloud actually goes away (it fades out over its last 100 ticks).
        int natural = (int) Math.max(600.0D, 0.25D * Math.pow(radius + 16.0D, 2.0D));
        int maxAge = Math.min(natural, org.ffp.hbm1201nuclear.common.config.NuclearConfig.cloudLifetime);
        entity.entityData.set(DATA_MAX_AGE, maxAge);
        entity.entityData.set(DATA_SCALE, radius * 0.005F);
        entity.entityData.set(DATA_TYPE, (byte) type);
        entity.entityData.set(DATA_AGE, 0);
        entity.moveTo(x, y, z, 0.0F, 0.0F);
        level.addFreshEntity(entity);
        return entity;
    }

    public int age() {
        return age;
    }

    public int maxAge() {
        return Math.max(1, entityData.get(DATA_MAX_AGE));
    }

    public float cloudScale() {
        return entityData.get(DATA_SCALE);
    }

    public int type() {
        return entityData.get(DATA_TYPE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_AGE, 0);
        this.entityData.define(DATA_MAX_AGE, 600);
        this.entityData.define(DATA_SCALE, 1.0F);
        this.entityData.define(DATA_TYPE, (byte) 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // Old: the synced AGE is a floor, the client may be slightly ahead.
            this.age = Math.max(this.age + 1, this.entityData.get(DATA_AGE));
            tickClient();
        } else {
            this.age++;
            this.entityData.set(DATA_AGE, this.age);
            if (this.age >= maxAge()) {
                discard();
            }
        }
    }

    /** Old {@code EntityNukeCloudSmall#onUpdate}: the expanding, terrain-following cloudlet ring. */
    private void tickClient() {
        if (this.age < SPAWN_END_AGE) {
            int count = this.age * 3;
            double ring = this.age * 2.0D;
            for (int i = 0; i < count; i++) {
                double angle = this.level().random.nextDouble() * Math.PI * 2.0D;
                double dx = Math.cos(angle) * ring;
                double dz = Math.sin(angle) * ring;
                int worldX = Mth.floor(this.getX() + dx);
                int worldZ = Mth.floor(this.getZ() + dz);
                if (!this.level().hasChunk(worldX >> 4, worldZ >> 4)) continue;
                int height = this.level().getHeight(
                    Heightmap.Types.MOTION_BLOCKING, worldX, worldZ);
                this.cloudlets.add(new Cloudlet(dx, height - this.getY() + 2.0D, dz, this.age));
            }
        }
        this.cloudlets.removeIf(cloudlet -> this.age > cloudlet.age() + CLOUDLET_LIFE);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        // Old custom render distance: 2 500 000 squared blocks (~1581 blocks).
        return distanceSqr < 2_500_000.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getInt("age");
        this.entityData.set(DATA_MAX_AGE, tag.getInt("maxAge"));
        this.entityData.set(DATA_SCALE, tag.getFloat("scale"));
        this.entityData.set(DATA_TYPE, tag.getByte("type"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("age", this.age);
        tag.putInt("maxAge", maxAge());
        tag.putFloat("scale", cloudScale());
        tag.putByte("type", (byte) type());
    }
}
