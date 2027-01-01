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
import org.ffp.hbm1201nuclear.common.init.ModEntities;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code ParticleMukeFlash} + {@code ParticleMukeCloud} + {@code ParticleMukeWave}: the cheap
 * mushroom cloud HBM used for small nuclear blasts (creeper, landmine, grenade, tiny nuke).
 *
 * <p>Unlike {@link NukeTorexEntity}'s tens of thousands of cloudlets this spawns 193 animated
 * explosion sprites (18 stem + 100 ground + 75 cap; the old float loop yields 18 stem steps), one
 * ground shockwave quad and 24 flare quads. All of it is simulated on the client; the entity
 * exists server-side only to own the lifetime. Positions, velocities and sprite sizes are
 * multiplied by {@code scale} so the same effect can cover a full-size warhead.</p>
 */
public class NukeMukeEntity extends Entity {

    private static final EntityDataAccessor<Float> DATA_SCALE =
        SynchedEntityData.defineId(NukeMukeEntity.class, EntityDataSerializers.FLOAT);

    /** Old {@code ParticleMukeFlash} spawns the clouds on its 15th tick. */
    public static final int SPAWN_TICK = 15;
    /** Flash 20 ticks, longest cloud 152 ticks, plus margin. */
    public static final int MAX_AGE = 190;
    public static final int WAVE_AGE = 25;

    public final List<Puff> puffs = new ArrayList<>();

    public boolean didPlaySound;
    public boolean didShake;

    private boolean spawned;

    public NukeMukeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static NukeMukeEntity spawn(ServerLevel level, double x, double y, double z,
                                       float radius) {
        NukeMukeEntity entity = new NukeMukeEntity(ModEntities.NUKE_MUKE.get(), level);
        entity.setEffectScale(Mth.clamp(radius / 30.0F, 1.0F, 6.0F));
        entity.moveTo(x, y, z, 0.0F, 0.0F);
        level.addFreshEntity(entity);
        return entity;
    }

    public void setEffectScale(float scale) {
        this.entityData.set(DATA_SCALE, scale);
    }

    public float getEffectScale() {
        return this.entityData.get(DATA_SCALE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            tickClient();
        } else if (this.tickCount > MAX_AGE) {
            discard();
        }
    }

    private void tickClient() {
        if (!this.spawned && this.tickCount >= SPAWN_TICK) {
            spawnPuffs();
            this.spawned = true;
        }
        if (!this.spawned) return;

        for (Puff puff : this.puffs) {
            updatePuff(puff);
        }
        this.puffs.removeIf(puff -> puff.dead);
    }

    /** Selftest hook: advances one client simulation step on the caller's thread. */
    public void debugTickClient() {
        tickClient();
    }

    private void spawnPuffs() {
        float scale = getEffectScale();
        double ox = getX();
        double oy = getY();
        double oz = getZ();

        // Old stem: d = 0 .. 1.8 step 0.1, tiny sideways drift, velocity d upward.
        for (double d = 0.0D; d <= 1.8D; d += 0.1D) {
            addPuff(ox, oy, oz,
                this.random.nextGaussian() * 0.05D, d + this.random.nextGaussian() * 0.02D,
                this.random.nextGaussian() * 0.05D, scale);
        }

        // Old ground ring: 100 puffs, half a block up, mostly outward.
        for (int i = 0; i < 100; i++) {
            addPuff(ox, oy + 0.5D, oz,
                this.random.nextGaussian() * 0.5D,
                this.random.nextInt(5) == 0 ? 0.02D : 0.0D,
                this.random.nextGaussian() * 0.5D, scale);
        }

        // Old mushroom cap: 75 puffs, mostly upward with a clamped horizontal spread.
        for (int i = 0; i < 75; i++) {
            double mx = this.random.nextGaussian() * 0.5D;
            double mz = this.random.nextGaussian() * 0.5D;
            if (mx * mx + mz * mz > 1.5D) {
                mx *= 0.5D;
                mz *= 0.5D;
            }
            double my = 1.8D + (this.random.nextDouble() * 3.0D - 1.5D)
                * (0.75D - (mx * mx + mz * mz)) * 0.5D;
            addPuff(ox, oy, oz, mx, my, mz, scale);
        }
    }

    private void addPuff(double x, double y, double z, double motionX, double motionY,
                         double motionZ, float scale) {
        float friction;
        int maxAge;
        int age = 0;

        // Old constructor picks friction/lifetime from the unscaled vertical velocity.
        if (motionY > 0.0D) {
            friction = 0.9F;
            if (motionY > 0.1D) {
                maxAge = 92 + this.random.nextInt(11) + (int) (motionY * 20.0D);
            } else {
                maxAge = 72 + this.random.nextInt(11);
            }
        } else if (motionY == 0.0D) {
            friction = 0.95F;
            maxAge = 52 + this.random.nextInt(11);
        } else {
            friction = 0.85F;
            maxAge = 122 + this.random.nextInt(31);
            age = 80;
        }

        this.puffs.add(new Puff(x, y, z,
            motionX * scale, motionY * scale, motionZ * scale,
            friction, age, maxAge));
    }

    private void updatePuff(Puff puff) {
        puff.prevX = puff.posX;
        puff.prevY = puff.posY;
        puff.prevZ = puff.posZ;

        puff.age++;
        puff.posX += puff.motionX;
        puff.posY += puff.motionY;
        puff.posZ += puff.motionZ;
        puff.motionX *= puff.friction;
        puff.motionY *= puff.friction;
        puff.motionZ *= puff.friction;

        // Old particles collided with the ground; the effect's origin is the ground plane.
        if (puff.posY < getY()) {
            puff.posY = getY();
            puff.motionY = 0.0D;
            puff.motionX *= 0.7D;
            puff.motionZ *= 0.7D;
        }

        if (puff.age >= puff.maxAge - 2) {
            puff.dead = true;
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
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
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /** One old {@code ParticleMukeCloud}. */
    public static final class Puff {
        public double posX;
        public double posY;
        public double posZ;
        public double prevX;
        public double prevY;
        public double prevZ;
        public double motionX;
        public double motionY;
        public double motionZ;
        public final float friction;
        public int age;
        public final int maxAge;
        public boolean dead;

        Puff(double x, double y, double z, double motionX, double motionY, double motionZ,
             float friction, int age, int maxAge) {
            this.posX = x;
            this.posY = y;
            this.posZ = z;
            this.prevX = x;
            this.prevY = y;
            this.prevZ = z;
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            this.friction = friction;
            this.age = age;
            this.maxAge = Math.max(1, maxAge);
        }

        /** Old sprite frame: 5×5 sheet, {@code age * 25 / maxAge}. */
        public int frame() {
            return Math.min(24, this.age * 25 / this.maxAge);
        }
    }
}
