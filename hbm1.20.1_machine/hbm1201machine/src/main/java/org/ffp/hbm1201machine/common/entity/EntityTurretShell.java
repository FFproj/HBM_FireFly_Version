package org.ffp.hbm1201machine.common.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.explosion.SmallNukeBlast;
import org.jetbrains.annotations.Nullable;

/**
 * Jeremy 240mm shell (old {@code EntityBulletBaseMK4} with a shell config): fast straight flight,
 * direct damage and an optional explosion on impact. APFSDS rounds have no blast; W9 uses the old
 * small-nuke path (smooth entity damage, chunk radiation and the muke cloud).
 */
public class EntityTurretShell extends Entity {

    private static final EntityDataAccessor<Float> DATA_DAMAGE =
        SynchedEntityData.defineId(EntityTurretShell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_RADIUS =
        SynchedEntityData.defineId(EntityTurretShell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BREAKS =
        SynchedEntityData.defineId(EntityTurretShell.class, EntityDataSerializers.BOOLEAN);
    /** Old {@code EntityArtilleryShell.getGravityVelocity}: 9.81 * 0.05 per tick. */
    private static final EntityDataAccessor<Boolean> DATA_BALLISTIC =
        SynchedEntityData.defineId(EntityTurretShell.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 4.0D;
    private static final double ARTILLERY_GRAVITY = 9.81D * 0.05D;

    @Nullable
    private Entity owner;
    private int life;
    /** Old {@code setWhistle}: play the mortar whistle at the impact coordinates once. */
    @Nullable
    private Vec3 whistleTarget;
    private boolean whistled;
    /** W9 rounds use the old small-nuke blast instead of the plain shell explosion. */
    private boolean nuke;

    public EntityTurretShell(EntityType<? extends EntityTurretShell> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(@Nullable Entity owner, Vec3 direction, float damage, float radius) {
        setup(owner, direction, damage, radius, SPEED, false);
    }

    public void setup(@Nullable Entity owner, Vec3 direction, float damage, float radius,
                      double speed) {
        setup(owner, direction, damage, radius, speed, false);
    }

    /**
     * {@code breakBlocks} mirrors the old shell configs: stock 240 mm rounds and the Arty's
     * classic round only damage entities (old {@code Lego.standardExplode}), while explosive
     * rounds carve terrain.
     */
    public void setup(@Nullable Entity owner, Vec3 direction, float damage, float radius,
                      double speed, boolean breakBlocks) {
        this.owner = owner;
        this.entityData.set(DATA_DAMAGE, damage);
        this.entityData.set(DATA_RADIUS, radius);
        this.entityData.set(DATA_BREAKS, breakBlocks);
        this.entityData.set(DATA_BALLISTIC, false);
        this.setDeltaMovement(direction.normalize().scale(speed));
    }

    /** Old {@code EntityArtilleryShell}: gravity arc, 600-tick budget instead of the flat 60. */
    public void setupBallistic(@Nullable Entity owner, Vec3 direction, float damage, float radius,
                               double speed, boolean breakBlocks) {
        setup(owner, direction, damage, radius, speed, breakBlocks);
        this.entityData.set(DATA_BALLISTIC, true);
    }

    private boolean ballistic() {
        return this.entityData.get(DATA_BALLISTIC);
    }

    /** Old {@code setWhistle(true)}: the shell warns the impact site with a mortar whistle. */
    public void setWhistleTarget(Vec3 target) {
        this.whistleTarget = target;
        this.whistled = false;
    }

    /** Old W9 {@code LAMBDA_NUKE_STANDARD}: radiation, a small mushroom cloud, no block damage. */
    public void setNuke(boolean nuke) {
        this.nuke = nuke;
    }

    private float damage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    private float radius() {
        return this.entityData.get(DATA_RADIUS);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DAMAGE, 50.0F);
        this.entityData.define(DATA_RADIUS, 10.0F);
        this.entityData.define(DATA_BREAKS, false);
        this.entityData.define(DATA_BALLISTIC, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (!ballistic() || this.tickCount % 2 == 0) {
                this.level().addParticle(ModParticles.SOYUZ_SMOKE.get(),
                    this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        if (++this.life > (ballistic() ? 600 : 60)) {
            explode();
            return;
        }
        if (ballistic()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -ARTILLERY_GRAVITY, 0.0D));
        }
        if (this.whistleTarget != null && !this.whistled) {
            // Old EntityArtilleryShell: speed * 18 > horizontal distance to the target.
            Vec3 motion = this.getDeltaMovement();
            double speed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            double dx = this.getX() - this.whistleTarget.x;
            double dz = this.getZ() - this.whistleTarget.z;
            if (speed * 18.0D > Math.sqrt(dx * dx + dz * dz)) {
                if (this.level() instanceof ServerLevel server) {
                    server.playSound(null, this.whistleTarget.x, this.whistleTarget.y,
                        this.whistleTarget.z, ModSounds.TURRET_MORTAR_WHISTLE.get(),
                        SoundSource.BLOCKS, 15.0F, 0.9F + server.random.nextFloat() * 0.2F);
                }
                this.whistled = true;
            }
        }

        Vec3 from = this.position();
        Vec3 to = from.add(this.getDeltaMovement());
        BlockHitResult hit = this.level().clip(new ClipContext(from, to,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            explode();
            return;
        }
        this.setPos(to);

        // Sweep the whole travelled segment: a 4-block/tick shell would tunnel through a mob
        // if only the end position were checked.
        net.minecraft.world.phys.AABB sweep = new net.minecraft.world.phys.AABB(from, to)
            .inflate(0.5D);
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

    private void explode() {
        if (!this.level().isClientSide) {
            if (this.nuke && this.level() instanceof ServerLevel server) {
                // Old LAMBDA_NUKE_STANDARD: ExplosionVNT radius 10 with
                // EntityProcessorCrossSmooth(2, 125).withRangeMod(1.5). It dealt entity damage
                // only (no blocks, no vanilla sound/particles); the muke cloud and sound follow.
                SmallNukeBlast.smoothDamage(server, this.getX(), this.getY(), this.getZ(),
                    radius(), 1.5F, damage());
                // Old incrementRad(..., 1F) + spawnMush: the chunk diamond and the LOW detector
                // burst the old W9 shell produced in addition to its VNT damage.
                SmallNukeBlast.radiation(server, this.getX(), this.getY(), this.getZ(), 1.0F);
                SmallNukeBlast.reportLow(server, this.getX(), this.getZ());
                org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity.spawn(server,
                    this.getX(), this.getY() + 0.5D, this.getZ(), Math.max(10.0F, radius()));
                server.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.WEAPON_MUKE_EXPLOSION.get(), SoundSource.BLOCKS, 15.0F, 1.0F);
            } else if (radius() > 0.0F) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), radius(),
                    this.entityData.get(DATA_BREAKS)
                        ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
            }
        }
        this.discard();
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
