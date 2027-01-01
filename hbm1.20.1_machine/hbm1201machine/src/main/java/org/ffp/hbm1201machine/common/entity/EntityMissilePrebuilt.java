package org.ffp.hbm1201machine.common.entity;

import com.fireflytech.core.api.radar.IRadarDetectable;
import com.fireflytech.core.api.radar.RadarTarget;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.item.ItemMissile;
import org.jetbrains.annotations.Nullable;

/**
 * M2b-3 first slice: one generic entity for the 28 pre-assembled missiles. It flies the same
 * ballistic solve as the custom missile and explodes with a tier-scaled HE blast; per-warhead
 * effects (cluster, nuclear, balefire, EMP, ...) are still to come.
 */
public class EntityMissilePrebuilt extends Entity implements IRadarDetectable {

    private static final EntityDataAccessor<String> DATA_ITEM =
        SynchedEntityData.defineId(EntityMissilePrebuilt.class, EntityDataSerializers.STRING);

    public int startX;
    public int startZ;
    public int targetX;
    public int targetZ;
    public double velocity;
    private boolean impacted;
    private int activationTimer;
    /** Old launch-pad radar command: lock the clicked blip instead of the proximity seeker. */
    @Nullable
    private Entity tracking;
    /** Client-only contrail sampling: previous tick position. */
    private double contrailX;
    private double contrailY;
    private double contrailZ;
    private boolean contrailStarted;

    public EntityMissilePrebuilt(EntityType<? extends EntityMissilePrebuilt> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, "");
    }

    public void launch(double x, double y, double z, int targetX, int targetZ,
                       ItemStack missile) {
        this.setPos(x, y, z);
        this.startX = Mth.floor(x);
        this.startZ = Mth.floor(z);
        this.targetX = targetX;
        this.targetZ = targetZ;
        this.setDeltaMovement(0.0D, 2.0D, 0.0D);
        this.entityData.set(DATA_ITEM,
            BuiltInRegistries.ITEM.getKey(missile.getItem()).toString());

        double dx = targetX + 0.5D - x;
        double dz = targetZ + 0.5D - z;
        double distance = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
        int ground = this.level().getHeight(
            Heightmap.Types.MOTION_BLOCKING, targetX, targetZ);
        double drop = Math.max(1.0D, y - (ground + 1.0D));
        double gravity = 0.08D;
        double initialUp = 2.0D;
        double flight = (initialUp + Math.sqrt(initialUp * initialUp + 2.0D * gravity * drop))
            / gravity;
        this.velocity = Mth.clamp(distance / Math.max(1.0D, flight), 0.05D, 4.0D);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (isAntiBallistic()) {
                tickAntiBallistic();
            } else {
                Vec3 motion = this.getDeltaMovement();
                Vec3 delta = new Vec3(this.targetX + 0.5D - this.getX(), 0.0D,
                    this.targetZ + 0.5D - this.getZ());
                if (delta.lengthSqr() > 0.16D) {
                    Vec3 direction = delta.normalize().scale(this.velocity);
                    motion = new Vec3(direction.x, motion.y, direction.z);
                }
                this.setDeltaMovement(motion.add(0.0D, -0.08D, 0.0D));
            }
        }

        this.move(MoverType.SELF, this.getDeltaMovement());

        if (this.level().isClientSide) {
            // Old EntityMissileAntiBallistic had no contrail; only the strike missiles did.
            if (!isAntiBallistic()) {
                MissileContrails.spawn(this.level(),
                    this.contrailX, this.contrailY, this.contrailZ,
                    this.getX(), this.getY(), this.getZ(), this.contrailStarted);
            }
            this.contrailX = this.getX();
            this.contrailY = this.getY();
            this.contrailZ = this.getZ();
            this.contrailStarted = true;
        }

        if (!this.level().isClientSide) {
            this.setYRot((float) (Math.atan2(this.targetX - this.getX(),
                this.targetZ - this.getZ()) * 180.0D / Math.PI));
            double horizontal = Math.sqrt(this.getDeltaMovement().x * this.getDeltaMovement().x
                + this.getDeltaMovement().z * this.getDeltaMovement().z);
            this.setXRot((float) (Math.atan2(this.getDeltaMovement().y, horizontal)
                * 180.0D / Math.PI) - 90.0F);

            boolean approaching = false;
            double dx = this.targetX + 0.5D - this.getX();
            double dz = this.targetZ + 0.5D - this.getZ();
            if (!isAntiBallistic() && dx * dx + dz * dz < 9.0D) {
                int ground = this.level().getHeight(
                    Heightmap.Types.MOTION_BLOCKING, this.targetX, this.targetZ);
                approaching = this.getY() <= ground + 1.5D;
            }
            if (approaching || this.horizontalCollision || this.verticalCollision
                || this.onGround() || this.getY() < this.level().getMinBuildHeight()) {
                this.impact();
            }
        }
    }

    private String itemPath() {
        String raw = this.entityData.get(DATA_ITEM);
        if (raw == null || raw.isEmpty()) return "";
        ResourceLocation key;
        try {
            key = new ResourceLocation(raw);
        } catch (RuntimeException e) {
            return "";
        }
        Item item = BuiltInRegistries.ITEM.get(key);
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id == null ? "" : id.getPath();
    }

    @Nullable
    private ItemMissile missileItem() {
        String raw = this.entityData.get(DATA_ITEM);
        if (raw == null || raw.isEmpty()) return null;
        try {
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(raw));
            return item instanceof ItemMissile missile ? missile : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public boolean isAntiBallistic() {
        return itemPath().contains("anti_ballistic");
    }

    /** Old launch-pad sendCommandEntity: the radar-selected blip takes priority over the seeker. */
    public void setTracking(@Nullable Entity target) {
        this.tracking = target;
    }

    /** Dev probe: -1 when no radar command is stored. Not persisted, like the old field. */
    public int debugTrackingId() {
        return this.tracking == null ? -1 : this.tracking.getId();
    }

    // ------------------------------------------------------------- IRadarDetectable

    private String radarTargetKey() {
        String path = itemPath();
        if (path.contains("anti_ballistic")) return "radar.target.abm";
        if (path.contains("shuttle")) return "radar.target.shuttle";
        if (path.contains("doomsday")) return "radar.target.doomsday";
        if (path.contains("decoy")) return "radar.target.tier4";
        ItemMissile missile = missileItem();
        if (missile == null) return "radar.target.unknown";
        return "radar.target.tier" + missile.tier.ordinal();
    }

    @Override
    public String radarName() {
        return Component.translatable(radarTargetKey()).getString();
    }

    /** The key lets a non-en_us client translate the blip locally. */
    @Override
    public String radarNameKey() {
        return radarTargetKey();
    }

    @Override
    public int blipLevel() {
        String path = itemPath();
        if (path.contains("anti_ballistic")) return RadarTarget.TIER_AB;
        if (path.contains("decoy")) return RadarTarget.TIER4;
        ItemMissile missile = missileItem();
        return missile == null ? RadarTarget.SPECIAL : missile.tier.ordinal();
    }

    /** Old EntityMissileAntiBallistic always returns false; ascending handled by RadarService. */
    @Override
    public boolean suppliesRedstone() {
        return !isAntiBallistic();
    }

    @Override
    public Category category() {
        return Category.MISSILE;
    }

    /** Old EntityMissileStealth.canBeSeenBy(Object) returned false for machine radars. */
    @Override
    public boolean canBeSeenByRadar() {
        return !itemPath().contains("stealth");
    }

    /** Old EntityMissileAntiBallistic: climb, lock the nearest missile, steer, intercept. */
    private void tickAntiBallistic() {
        activationTimer++;
        Entity target = resolveTrackingTarget();
        if (target == null) target = findAbmTarget();
        if (activationTimer < 40 || target == null) {
            this.setDeltaMovement(0.0D, 1.5D, 0.0D);
            if (activationTimer > 600 && target == null) this.discard();
            return;
        }
        Vec3 aim = new Vec3(
            target.getX() + target.getDeltaMovement().x * 10.0D - this.getX(),
            target.getY() + target.getDeltaMovement().y * 10.0D - this.getY(),
            target.getZ() + target.getDeltaMovement().z * 10.0D - this.getZ());
        if (aim.lengthSqr() > 1.0E-4D) {
            aim = aim.normalize().scale(1.5D);
        }
        this.setDeltaMovement(aim);
        if (this.distanceToSqr(target) < 100.0D) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 15.0F, true,
                Level.ExplosionInteraction.TNT);
            this.discard();
        }
    }

    /** Drops a stale radar lock (removed, dead, or changed dimension) and returns the live one. */
    @Nullable
    private Entity resolveTrackingTarget() {
        if (this.tracking == null) return null;
        if (!this.tracking.isAlive() || this.tracking.level() != this.level()) {
            this.tracking = null;
            return null;
        }
        return this.tracking;
    }

    @Nullable
    private Entity findAbmTarget() {
        Entity best = null;
        double bestDistance = 256.0D * 256.0D;
        for (Entity candidate : this.level().getEntitiesOfClass(Entity.class,
            this.getBoundingBox().inflate(256.0D))) {
            if (candidate == this) continue;
            boolean missile;
            if (candidate instanceof EntityMissileCustom) {
                missile = true;
            } else if (candidate instanceof EntityMissilePrebuilt other) {
                missile = !other.isAntiBallistic() && !other.itemPath().contains("stealth");
            } else {
                missile = false;
            }
            if (!missile) continue;
            double distance = this.distanceToSqr(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private void impact() {
        if (this.impacted) return;
        this.impacted = true;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(this.entityData.get(DATA_ITEM)));
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String path = id == null ? "" : id.getPath();
        WarheadEffects.Kind kind = WarheadEffects.forMissileId(path);
        float strength = 4.0F;
        if (item instanceof ItemMissile missile) {
            strength = WarheadEffects.tierStrength(missile.tier.ordinal());
        }
        if (path.contains("volcano")) strength = 10.0F;
        if (path.contains("anti_ballistic")) strength = 15.0F;
        if (path.contains("stealth")) strength = 20.0F;
        if (path.contains("shuttle")) strength = 20.0F;

        if (kind == WarheadEffects.Kind.NUCLEAR) {
            int radius = org.ffp.hbm1201nuclear.common.config.NuclearConfig.missileRadius;
            boolean mirv = path.contains("nuclear_cluster") || path.contains("doomsday");
            if (path.contains("doomsday_rusted")) mirv = false;
            WarheadEffects.nuclear(this.level(), this.getX(), this.getY(), this.getZ(),
                radius, mirv);
        } else if (kind == WarheadEffects.Kind.TAINT) {
            WarheadEffects.taint(this.level(), this, this.getX(), this.getY(), this.getZ());
        } else if (kind == WarheadEffects.Kind.EMP) {
            WarheadEffects.emp(this.level(), this.getX(), this.getY(), this.getZ(), 50);
        } else if (path.contains("volcano")) {
            WarheadEffects.volcano(this.level(), this, this.getX(), this.getY(), this.getZ());
        } else {
            WarheadEffects.detonate(this.level(), this, this.getX(), this.getY(),
                this.getZ(), kind, strength);
        }
        this.discard();
    }

    /** Client render helper. */
    public ItemStack visualStack() {
        Item item = BuiltInRegistries.ITEM.get(
            new ResourceLocation(this.entityData.get(DATA_ITEM)));
        return new ItemStack(item);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("startX", this.startX);
        tag.putInt("startZ", this.startZ);
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        tag.putDouble("velocity", this.velocity);
        tag.putInt("activationTimer", this.activationTimer);
        tag.putString("missile", this.entityData.get(DATA_ITEM));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.startX = tag.getInt("startX");
        this.startZ = tag.getInt("startZ");
        this.targetX = tag.getInt("targetX");
        this.targetZ = tag.getInt("targetZ");
        this.velocity = tag.getDouble("velocity");
        this.activationTimer = tag.getInt("activationTimer");
        this.entityData.set(DATA_ITEM, tag.getString("missile"));
    }
}
