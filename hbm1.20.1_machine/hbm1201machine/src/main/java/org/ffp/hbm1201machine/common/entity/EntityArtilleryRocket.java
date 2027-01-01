package org.ffp.hbm1201machine.common.entity;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.turret.TurretBlast;
import org.ffp.hbm1201nuclear.common.explosion.SmallNukeBlast;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code EntityArtilleryRocket}: a guided 227/610 mm artillery rocket. The reference flew at
 * 25 blocks/tick with a predictive targeting + ballistic-arc steering pair and dropped a warhead
 * specific explosion; this port keeps the launch speed, steers toward a fixed target point with a
 * per-tick course blend and explodes by pod type.
 */
public class EntityArtilleryRocket extends Entity {

    private static final EntityDataAccessor<Float> DATA_TX =
        SynchedEntityData.defineId(EntityArtilleryRocket.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TY =
        SynchedEntityData.defineId(EntityArtilleryRocket.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TZ =
        SynchedEntityData.defineId(EntityArtilleryRocket.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TYPE =
        SynchedEntityData.defineId(EntityArtilleryRocket.class, EntityDataSerializers.INT);

    private static final double SPEED = 25.0D;
    private static final double COURSE_BLEND = 0.15D;
    private int life;

    public EntityArtilleryRocket(EntityType<? extends EntityArtilleryRocket> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(Vec3 direction, Vec3 target, int podType) {
        this.entityData.set(DATA_TX, (float) target.x);
        this.entityData.set(DATA_TY, (float) target.y);
        this.entityData.set(DATA_TZ, (float) target.z);
        this.entityData.set(DATA_TYPE, podType);
        this.setDeltaMovement(direction.normalize().scale(SPEED));
    }

    public int podType() {
        return this.entityData.get(DATA_TYPE);
    }

    public Vec3 target() {
        return new Vec3(this.entityData.get(DATA_TX), this.entityData.get(DATA_TY),
            this.entityData.get(DATA_TZ));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TX, 0.0F);
        this.entityData.define(DATA_TY, 0.0F);
        this.entityData.define(DATA_TZ, 0.0F);
        this.entityData.define(DATA_TYPE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTrail();
            return;
        }
        if (++this.life > 400) {
            explode();
            return;
        }

        Vec3 target = target();
        Vec3 pos = position();
        double distance = target.distanceTo(pos);
        Vec3 motion = this.getDeltaMovement();
        double speed = motion.length();
        if (speed < 1.0E-4D) {
            speed = SPEED;
        }

        if (distance <= speed * 1.5D) {
            // Old disableSteering: point straight at the coordinates and stop correcting.
            this.setDeltaMovement(distance < 1.0E-4D ? motion
                : target.subtract(pos).normalize().scale(speed));
        } else {
            Vec3 desired = target.subtract(pos).normalize();
            Vec3 steered = motion.normalize().scale(1.0D - COURSE_BLEND)
                .add(desired.scale(COURSE_BLEND)).normalize().scale(speed);
            this.setDeltaMovement(steered);
        }

        Vec3 from = pos;
        Vec3 to = from.add(this.getDeltaMovement());
        BlockHitResult hit = this.level().clip(new ClipContext(from, to,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            explode();
            return;
        }
        this.setPos(to);

        // The rocket covers 25 blocks per tick; sweep the whole segment for a victim.
        AABB sweep = new AABB(from, to).inflate(1.0D);
        for (Entity entity : this.level().getEntities(this, sweep)) {
            if (!(entity instanceof LivingEntity) || entity.isSpectator()) continue;
            entity.invulnerableTime = 0;
            entity.hurt(this.level().damageSources().generic(), 50.0F);
            explode();
            return;
        }
        if (distance < 2.0D) {
            explode();
        }
    }

    private void clientTrail() {
        if (this.tickCount % 2 == 0) {
            this.level().addParticle(ModParticles.MISSILE_CONTRAIL_KEROSENE.get(),
                this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    private void explode() {
        if (!this.level().isClientSide) {
            int type = podType();
            if (type == ModItems.HIMARS_MINI_NUKE
                && this.level() instanceof net.minecraft.server.level.ServerLevel server) {
                // Old ExplosionNukeSmall.PARAMS_MEDIUM: 25 shrapnels, a 64-resolution NODROP
                // block carve (NOHURT, no sound/particles), killRadius 55 at 250 damage,
                // radiation level 3 (radMod 1) and the muke cloud.
                org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity.burst(
                    server, this.getX(), this.getY() + 0.5D, this.getZ(), 25);
                SmallNukeBlast.explodeBlocks(server, this, this.getX(), this.getY(),
                    this.getZ(), 20.0F);
                SmallNukeBlast.killDamage(server, this.getX(), this.getY(), this.getZ());
                SmallNukeBlast.radiation(server, this.getX(), this.getY(), this.getZ(), 1.0F);
                org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity.spawn(server,
                    this.getX(), this.getY() + 0.5D, this.getZ(), 20.0F);
                server.playSound(null, this.getX(), this.getY(), this.getZ(),
                    org.ffp.hbm1201machine.common.init.ModSounds.WEAPON_MUKE_EXPLOSION.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 15.0F, 1.0F);
            } else {
                TurretBlast.explode(this.level(), this, position(),
                    ModItems.himarsRadius(type), ModItems.himarsBreaksBlocks(type));
            }
            if (ModItems.himarsIgnites(type)) {
                igniteAround();
            }
        }
        this.discard();
    }

    /** Old WP/thermobaric warheads set fire to air cells next to flammable ground. */
    private void igniteAround() {
        int r = 4;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    var pos = this.blockPosition().offset(dx, dy, dz);
                    if (!this.level().isEmptyBlock(pos)) continue;
                    var below = pos.below();
                    if (this.level().getBlockState(below).isSolidRender(this.level(), below)) {
                        this.level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                    }
                }
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("tx", this.entityData.get(DATA_TX));
        tag.putFloat("ty", this.entityData.get(DATA_TY));
        tag.putFloat("tz", this.entityData.get(DATA_TZ));
        tag.putInt("type", podType());
        tag.putInt("life", this.life);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_TX, tag.getFloat("tx"));
        this.entityData.set(DATA_TY, tag.getFloat("ty"));
        this.entityData.set(DATA_TZ, tag.getFloat("tz"));
        this.entityData.set(DATA_TYPE, tag.getInt("type"));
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

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Nullable
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0D);
    }
}
