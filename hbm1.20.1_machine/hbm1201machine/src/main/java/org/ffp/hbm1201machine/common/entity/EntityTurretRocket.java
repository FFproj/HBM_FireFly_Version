package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.jetbrains.annotations.Nullable;

/**
 * Richard turret rocket (old {@code EntityBulletBaseMK4} with a rocket config): accelerates to
 * 1.2 blocks/tick, flies straight, damages the entity it hits and explodes on impact. The visual
 * is a short smoke/flame trail rather than a model.
 */
public class EntityTurretRocket extends Entity {

    private static final EntityDataAccessor<Float> DATA_DAMAGE =
        SynchedEntityData.defineId(EntityTurretRocket.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_RADIUS =
        SynchedEntityData.defineId(EntityTurretRocket.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_FIRE =
        SynchedEntityData.defineId(EntityTurretRocket.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private Entity owner;
    private int life;

    public EntityTurretRocket(EntityType<? extends EntityTurretRocket> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(@Nullable Entity owner, Vec3 direction, float damage, float radius,
                      boolean fire) {
        this.owner = owner;
        this.entityData.set(DATA_DAMAGE, damage);
        this.entityData.set(DATA_RADIUS, radius);
        this.entityData.set(DATA_FIRE, fire);
        this.setDeltaMovement(direction.normalize().scale(0.35D));
    }

    private float damage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    private float radius() {
        return this.entityData.get(DATA_RADIUS);
    }

    private boolean fire() {
        return this.entityData.get(DATA_FIRE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DAMAGE, 30.0F);
        this.entityData.define(DATA_RADIUS, 5.0F);
        this.entityData.define(DATA_FIRE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTrail();
            return;
        }
        if (++this.life > 300) {
            explode();
            return;
        }

        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) {
            double speed = Math.min(1.2D, motion.length() + 0.04D);
            motion = motion.normalize().scale(speed);
            this.setDeltaMovement(motion);
        }

        Vec3 from = this.position();
        Vec3 to = from.add(motion);
        BlockHitResult hit = this.level().clip(new ClipContext(from, to,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            explode();
            return;
        }
        this.setPos(to);

        net.minecraft.world.phys.AABB sweep = new net.minecraft.world.phys.AABB(from, to)
            .inflate(0.4D);
        for (Entity entity : this.level().getEntities(this, sweep)) {
            if (!(entity instanceof LivingEntity) || entity == this.owner
                || entity.isSpectator()) {
                continue;
            }
            entity.invulnerableTime = 0;
            entity.hurt(this.level().damageSources().generic(), damage());
            explode();
            return;
        }
    }

    private void clientTrail() {
        this.level().addParticle(ModParticles.SOYUZ_SMOKE.get(),
            this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        this.level().addParticle(ModParticles.SOYUZ_FLAME.get(),
            this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
    }

    private void explode() {
        if (!this.level().isClientSide) {
            float radius = radius();
            if (radius > 0.0F) {
                // Old turret rockets all used Lego.standardExplode, which has no block allocator:
                // entity damage only, no terrain damage and no dropped blocks.
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), radius,
                    Level.ExplosionInteraction.NONE);
            }
            if (fire()) {
                igniteAround();
            }
        }
        this.discard();
    }

    /** Old incendiary/white-phosphorus rockets set fire to air cells next to flammable blocks. */
    private void igniteAround() {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    var pos = this.blockPosition().offset(dx, dy, dz);
                    if (!this.level().isEmptyBlock(pos)) continue;
                    BlockState below = this.level().getBlockState(pos.below());
                    if (below.isSolidRender(this.level(), pos.below())) {
                        this.level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                    }
                }
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("life", this.life);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.life = tag.getInt("life");
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }
}
