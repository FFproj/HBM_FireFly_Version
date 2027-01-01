package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201nuclear.client.NukeFlashOverlay;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

/**
 * Old {@code EntityCloudFleija}: the cyan ball and shockwave of F.L.E.I.J.A.
 *
 * <p>The old entity lived for {@code radius} ticks, called {@code lastLightningBolt = 2} every
 * tick (a permanent sky flash) and rendered a cyan sphere plus an expanding 5x shockwave sphere
 * that faded out at half its lifetime. This port keeps the entity lifetime and hands the geometry
 * to {@code FleijaCloudRenderer}.</p>
 *
 * <p>Reduced frequencies to keep the effect cheap: the sky flash is raised every 8 ticks (old:
 * every tick) and thunder plays every 20 ticks (old {@code EntityNukeExplosionMK3}: every tick).
 * Both are client-local; the server only spawns and discards the entity.</p>
 */
public class FleijaCloudEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_MAX_AGE =
        SynchedEntityData.defineId(FleijaCloudEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RAINBOW =
        SynchedEntityData.defineId(FleijaCloudEntity.class, EntityDataSerializers.BOOLEAN);

    /** Old {@code lastLightningBolt = 2} ran every tick; this is 1/8 of that. */
    private static final int FLASH_INTERVAL = 8;
    /** Old MK3 thundered every tick; this keeps two or three rumbles over the cloud's life. */
    private static final int THUNDER_INTERVAL = 20;

    public FleijaCloudEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static FleijaCloudEntity spawn(ServerLevel level, BlockPos pos, int maxAge) {
        FleijaCloudEntity cloud =
            new FleijaCloudEntity(ModEntities.FLEIJA_CLOUD.get(), level);
        cloud.setMaxAge(maxAge);
        cloud.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(cloud);
        return cloud;
    }

    /** Old {@code EntityCloudFleijaRainbow}: same cloud, rainbow-cycling renderer. */
    public static FleijaCloudEntity spawnRainbow(ServerLevel level, BlockPos pos, int maxAge) {
        FleijaCloudEntity cloud = spawn(level, pos, maxAge);
        cloud.entityData.set(DATA_RAINBOW, true);
        return cloud;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_MAX_AGE, 50);
        this.entityData.define(DATA_RAINBOW, false);
    }

    public boolean rainbow() {
        return this.entityData.get(DATA_RAINBOW);
    }

    public int maxAge() {
        return this.entityData.get(DATA_MAX_AGE);
    }

    public void setMaxAge(int maxAge) {
        this.entityData.set(DATA_MAX_AGE, Math.max(1, maxAge));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        // The old renderer checked distance < 25000 (150 blocks); the shockwave reaches ~125.
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTick();
        } else if (this.tickCount >= maxAge()) {
            discard();
        }
    }

    private void clientTick() {
        int age = this.tickCount;
        int maxAge = maxAge();
        int flashColor = 0x00FFFF;
        if (rainbow()) {
            flashColor = net.minecraft.util.Mth.hsvToRgb((age * 0.03F) % 1.0F, 0.8F, 1.0F);
        }
        if (age <= 1) {
            // First frame: a cyan/rainbow flash, then the reduced sky-flash schedule below.
            NukeFlashOverlay.trigger(flashColor, 150, 0.20F);
        } else if (age <= maxAge / 2 && (age - 1) % FLASH_INTERVAL == 0) {
            // The old sky flash brightened the world every tick; 8 ticks apart reads as distant
            // lightning without repainting the overlay 50 times.
            NukeFlashOverlay.trigger(flashColor, 150, 0.16F);
        }

        if (this.level() instanceof ClientLevel client
            && age <= maxAge && (age - 1) % THUNDER_INTERVAL == 0) {
            client.playLocalSound(getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER, 4.0F, 0.8F + this.random.nextFloat() * 0.2F, false);
        }
    }

    // The cloud is a pure visual; a running FleijaBlast respawns it after a reload.
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean save(CompoundTag tag) {
        return false;
    }
}
