package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import com.fireflytech.core.common.radiation.RadiationExposure;

import java.util.List;

/**
 * Old {@code EntityCreeperNuclear}: a creeper variant with a constant radiation aura that
 * detonates into a nuclear explosion.
 *
 * <ul>
 *   <li>every tick, living entities within ±5 blocks receive the old
 *       {@code contaminate(0.25)} (5 RAD/s; radBuf, hazmat and immunity apply);</li>
 *   <li>50 HP / 0.3 speed, radiation-immune (old {@code ContaminationUtil.immuneEntities});</li>
 *   <li>fuse 75 ticks; on ignition it detonates through the shared {@code ExplosionEngine}
 *       (radius 50 and 2500 contamination when charged, 20 / 500 otherwise; block damage only
 *       with {@code mobGriefing});</li>
 *   <li>drops TNT on a normal death.</li>
 * </ul>
 *
 * <p>Vanilla's private creeper fuse is suppressed ({@link #setSwellDir} always stores -1) so the
 * default explosion never fires; {@link #getSwelling} reports our own synced timer to the vanilla
 * creeper model instead.</p>
 */
public class NuclearCreeper extends Creeper {

    /** Old {@code fuseTime}. */
    public static final int FUSE = 75;
    private static final EntityDataAccessor<Integer> DATA_SWELL =
        SynchedEntityData.defineId(NuclearCreeper.class, EntityDataSerializers.INT);

    private int swell;
    private int oldSwell;

    public NuclearCreeper(EntityType<? extends NuclearCreeper> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 50.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.3D)
            .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SWELL, 0);
    }

    /** Always keep the vanilla swell at 0: our own timer drives the nuclear detonation. */
    @Override
    public void setSwellDir(int dir) {
        super.setSwellDir(-1);
    }

    @Override
    public float getSwelling(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, this.oldSwell, this.swell) / (FUSE - 2.0F),
            0.0F, 1.0F);
    }

    @Override
    public void tick() {
        this.oldSwell = this.swell;
        super.tick(); // vanilla Creeper.tick sees swellDir -1 and never explodes on its own

        if (this.level().isClientSide) {
            this.swell = this.entityData.get(DATA_SWELL);
            return;
        }

        boolean fuseLit = this.isIgnited();
        LivingEntity target = this.getTarget();
        if (!fuseLit && target != null && this.distanceToSqr(target) < 49.0D
            && this.getSensing().hasLineOfSight(target)) {
            fuseLit = true;
        }

        int next = fuseLit ? Math.min(this.swell + 1, FUSE) : Math.max(this.swell - 1, 0);
        if (this.swell == 0 && next > 0) {
            this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
        }
        this.swell = next;
        this.entityData.set(DATA_SWELL, next);

        this.radiateNearby();
        if (next >= FUSE) {
            this.detonate();
        }
    }

    /** Old onUpdate: ±5 blocks, 0.25 RAD per tick (5 RAD/s), excluding itself. */
    private void radiateNearby() {
        List<Entity> nearby = this.level().getEntities(this, this.getBoundingBox().inflate(5.0D),
            entity -> entity instanceof LivingEntity && entity != this);
        for (Entity entity : nearby) {
            RadiationExposure.contaminate((LivingEntity) entity, 0.25D);
        }
    }

    /** Old func_146077_cc: nuclear detonation through the shared engine. */
    private void detonate() {
        if (!(this.level() instanceof ServerLevel level)) return;
        boolean grief = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        float radius = this.isPowered() ? 50.0F : 20.0F;
        float radiation = this.isPowered() ? 2500.0F : 500.0F;
        ExplosionSpec spec = ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(radius)
            .radiation(radiation)
            .crater(grief)
            .fire(grief)
            .entityDamage(1.0D)
            .build();
        // Nuclear specs always use the paced Balefire column/ring crater
        // (ExplosionEngineImpl#detonateScheduled).
        ExplosionEngine.detonateScheduled(level, this.blockPosition(), spec);
        this.discard();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(new ItemStack(Items.TNT));
    }
}
