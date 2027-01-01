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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201nuclear.client.NukeFlashOverlay;
import org.ffp.hbm1201nuclear.common.init.ModEntities;

/**
 * Old {@code EntityCloudSolinium}: the expanding cyan sphere of The Blue Rinse.
 *
 * <p>The server only spawns the entity and discards it after {@code maxAge} ticks; the age is
 * simulated on both sides from {@link #tickCount}, so there are no per-tick packets. All rendering
 * work lives in {@code SoliniumCloudRenderer}.</p>
 *
 * <p>This port adds ground flames that the old entity did not have: while the sphere grows, the
 * client scatters long-lived blue flame particles on the terrain surface inside its footprint.
 * They are client-only particles (no blocks, no damage, no server cost) and outlive the cloud by
 * roughly 20 seconds.</p>
 */
public class SoliniumCloudEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_MAX_AGE =
        SynchedEntityData.defineId(SoliniumCloudEntity.class, EntityDataSerializers.INT);

    /** Cap on the long-lived ground flames; ~3/tick over a 150-tick cloud stays under it. */
    private static final int MAX_GROUND_FLAMES = 480;

    private int spawnedFlames;

    public SoliniumCloudEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static SoliniumCloudEntity spawn(ServerLevel level, BlockPos pos, int maxAge) {
        SoliniumCloudEntity cloud =
            new SoliniumCloudEntity(ModEntities.SOLINIUM_CLOUD.get(), level);
        cloud.setMaxAge(maxAge);
        cloud.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(cloud);
        return cloud;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_MAX_AGE, 150);
    }

    public int maxAge() {
        return this.entityData.get(DATA_MAX_AGE);
    }

    public void setMaxAge(int maxAge) {
        this.entityData.set(DATA_MAX_AGE, Math.max(1, maxAge));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        // The sphere is up to 75 blocks across while the blast radius is 150; never distance-cull.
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
        if (this.tickCount == 1) {
            // Cyan ignition flash (old overlay was white; the rinse reuses it with its own tint).
            NukeFlashOverlay.trigger(0x27FFDA, 600, 0.35F);
        }
        // Reduced from every second to every two seconds: the thunder is atmospheric, and the
        // sound packet plus mixing is the only per-tick cost this entity has left.
        if (this.level() instanceof ClientLevel client && this.tickCount % 40 == 0) {
            client.playLocalSound(getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER, 4.0F, 0.8F + this.random.nextFloat() * 0.2F, false);
        }

        int radius = Math.min(this.tickCount, maxAge());
        if (radius <= 0) return;
        // The old renderer scaled sphere_new.obj (radius 0.5) by age, so the visible sphere is
        // half the blast radius. Ground flames follow the same footprint.
        double visualRadius = radius * 0.5D;
        int count = 2 + radius / 75;
        for (int i = 0; i < count && spawnedFlames < MAX_GROUND_FLAMES; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double distance = visualRadius * Math.sqrt(this.random.nextDouble());
            int x = Mth.floor(getX() + Math.cos(angle) * distance);
            int z = Mth.floor(getZ() + Math.sin(angle) * distance);
            if (!this.level().hasChunk(x >> 4, z >> 4)) continue;
            int y = this.level().getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            this.level().addParticle(ModParticles.SOLINIUM_FLAME.get(),
                x + 0.5D, y + 0.05D, z + 0.5D, 0.0D, 0.0D, 0.0D);
            spawnedFlames++;
        }
    }

    // The cloud is a pure visual and must not survive a save/restart; a running SoliniumBlast
    // respawns it from its own tick.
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
