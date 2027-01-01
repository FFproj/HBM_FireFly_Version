package org.ffp.hbm1201machine.common.entity;

import com.fireflytech.core.api.radar.IRadarDetectable;
import com.fireflytech.core.api.radar.RadarTarget;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.ffp.hbm1201machine.common.item.ItemCustomMissile;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;

/**
 * Old {@code EntityMissileCustom}: a missile assembled from parts, flying a ballistic-ish arc to
 * a target column and exploding on impact.
 *
 * <p>Flight numbers come from the parts (fuselage fuel capacity, thruster consumption) and the
 * old guidance model: velocity ramps to 4 over ~4 s, thrust pulls toward the target column while
 * the missile is climbing, and gravity takes over once it stops burning.</p>
 *
 * <p>M3a implements the HE impact only; the other warheads need the nuke/balefire/chaos systems
 * from the later batches.</p>
 */
public class EntityMissileCustom extends Entity implements IRadarDetectable {

    private static final EntityDataAccessor<String> DATA_WARHEAD =
        SynchedEntityData.defineId(EntityMissileCustom.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FUSELAGE =
        SynchedEntityData.defineId(EntityMissileCustom.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_THRUSTER =
        SynchedEntityData.defineId(EntityMissileCustom.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FINS =
        SynchedEntityData.defineId(EntityMissileCustom.class, EntityDataSerializers.STRING);

    public int startX;
    public int startZ;
    public int targetX;
    public int targetZ;
    public double velocity;
    public float fuel;
    public float consumption;
    private boolean impacted;
    /** Client-only contrail sampling: previous tick position. */
    private double contrailX;
    private double contrailY;
    private double contrailZ;
    private boolean contrailStarted;

    public EntityMissileCustom(EntityType<? extends EntityMissileCustom> type, Level level) {
        super(type, level);
        // Collisions are wanted: hitting terrain is the impact trigger (old EntityThrowable).
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_WARHEAD, "");
        this.entityData.define(DATA_FUSELAGE, "");
        this.entityData.define(DATA_THRUSTER, "");
        this.entityData.define(DATA_FINS, "");
    }

    /** Arms the missile at {@code (x,y,z)} and points it at the target column. */
    public void launch(double x, double y, double z, int targetX, int targetZ,
                       ItemStack assembled) {
        this.setPos(x, y, z);
        this.startX = Mth.floor(x);
        this.startZ = Mth.floor(z);
        this.targetX = targetX;
        this.targetZ = targetZ;
        this.setDeltaMovement(0.0D, 2.0D, 0.0D);

        double dx = targetX + 0.5D - x;
        double dz = targetZ + 0.5D - z;
        double distance = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
        // Ballistic guide: pick the horizontal speed that covers the distance in the time the
        // vertical motion needs to fall back to the target ground. The 1.7.10 accel/decel pair
        // does not reproduce long-range horizontal travel in this port, so M3a uses this
        // equivalent and keeps the arc.
        int ground = this.level().getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, targetX, targetZ);
        double drop = Math.max(1.0D, y - (ground + 1.0D));
        double gravity = 0.08D;
        double initialUp = 2.0D;
        double flight = (initialUp + Math.sqrt(initialUp * initialUp + 2.0D * gravity * drop))
            / gravity;
        this.velocity = Mth.clamp(distance / Math.max(1.0D, flight), 0.05D, 4.0D);

        storePart(DATA_WARHEAD, assembled, ItemCustomMissile.WARHEAD);
        storePart(DATA_FUSELAGE, assembled, ItemCustomMissile.FUSELAGE);
        storePart(DATA_THRUSTER, assembled, ItemCustomMissile.THRUSTER);
        storePart(DATA_FINS, assembled, ItemCustomMissile.STABILITY);

        ItemMissilePart fuselage = part(DATA_FUSELAGE);
        ItemMissilePart thruster = part(DATA_THRUSTER);
        this.fuel = fuselage == null ? 1_000.0F : (Float) fuselage.attributes[1];
        this.consumption = thruster == null ? 1.0F : (Float) thruster.attributes[1];
    }

    private void storePart(EntityDataAccessor<String> key, ItemStack assembled, String nbtKey) {
        this.entityData.set(key, missilePartName(assembled, nbtKey));
    }

    private static String missilePartName(ItemStack assembled, String nbtKey) {
        if (assembled == null || assembled.isEmpty() || assembled.getTag() == null) return "";
        return assembled.getTag().getString(nbtKey);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            Vec3 delta = new Vec3(this.targetX + 0.5D - this.getX(), 0.0D,
                this.targetZ + 0.5D - this.getZ());
            if (hasPropulsion()) {
                this.fuel -= this.consumption;
                if (delta.lengthSqr() > 0.16D) {
                    Vec3 direction = delta.normalize().scale(this.velocity);
                    motion = new Vec3(direction.x, motion.y, direction.z);
                }
            } else {
                motion = new Vec3(motion.x * 0.99D, motion.y, motion.z * 0.99D);
            }
            this.setDeltaMovement(motion.add(0.0D, -0.08D, 0.0D));
        }

        this.move(MoverType.SELF, this.getDeltaMovement());

        if (this.level().isClientSide) {
            // The fuselage name is synced even though the server-side fuel counter is not, so a
            // part lookup is the client's reliable "this missile has a motor" test.
            SimpleParticleType contrail = contrailType(part(DATA_FUSELAGE));
            if (contrail != null) {
                // Old ClientEffects.Contrail for custom missiles sat in place instead of drifting.
                MissileContrails.spawn(this.level(),
                    this.contrailX, this.contrailY, this.contrailZ,
                    this.getX(), this.getY(), this.getZ(), this.contrailStarted, contrail, 0.0D);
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
            if (dx * dx + dz * dz < 9.0D) {
                int ground = this.level().getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    this.targetX, this.targetZ);
                approaching = this.getY() <= ground + 1.5D;
            }
            if (approaching || this.horizontalCollision || this.verticalCollision
                || this.onGround() || this.getY() < this.level().getMinBuildHeight()) {
                this.impact();
            }
        }
    }

    /** Old {@code FuelType.contrail} lookup; xenon had no preset and leaves no trail. */
    private static SimpleParticleType contrailType(ItemMissilePart fuselage) {
        if (fuselage == null || fuselage.attributes == null || fuselage.attributes.length == 0) {
            return null;
        }
        if (!(fuselage.attributes[0] instanceof ItemMissilePart.FuelType fuel)) return null;
        return switch (fuel) {
            case KEROSENE -> ModParticles.MISSILE_CONTRAIL_KEROSENE.get();
            case SOLID -> ModParticles.MISSILE_CONTRAIL_SOLID.get();
            case HYDROGEN -> ModParticles.MISSILE_CONTRAIL_HYDROGEN.get();
            case BALEFIRE -> ModParticles.MISSILE_CONTRAIL_BALEFIRE.get();
            case XENON -> null;
        };
    }

    public boolean hasPropulsion() {
        return this.fuel > 0.0F;
    }

    /** Detonates with the warhead's punch and removes the missile. */
    public void impact() {
        if (this.impacted) return;
        this.impacted = true;
        ItemMissilePart warhead = part(DATA_WARHEAD);
        float punch = warhead == null ? 15.0F : (Float) warhead.attributes[1];
        float strength = Mth.clamp(punch * 0.3F, 2.0F, 8.0F);
        WarheadEffects.Kind kind = warhead == null ? WarheadEffects.Kind.HE
            : WarheadEffects.forWarheadName(String.valueOf(warhead.attributes[0]));
        if (kind == WarheadEffects.Kind.NUCLEAR) {
            int radius = Mth.clamp((int) (punch * 6.0F), 20, 100);
            WarheadEffects.nuclear(this.level(), this.getX(), this.getY(), this.getZ(),
                radius, false);
        } else if (kind == WarheadEffects.Kind.BALEFIRE) {
            WarheadEffects.balefire(this.level(), this.getX(), this.getY(), this.getZ(), 50);
        } else if (kind == WarheadEffects.Kind.N2) {
            int radius = Mth.clamp((int) (punch * 6.0F), 20, 100);
            WarheadEffects.nuclearNoRad(this.level(), this.getX(), this.getY(), this.getZ(),
                radius);
        } else if (kind == WarheadEffects.Kind.TAINT) {
            WarheadEffects.taint(this.level(), this, this.getX(), this.getY(), this.getZ());
        } else {
            WarheadEffects.detonate(this.level(), this, this.getX(), this.getY(),
                this.getZ(), kind, strength);
        }
        this.discard();
    }

    /** Client render helper: a {@code missile_custom} stack carrying the synced part names. */
    public ItemStack visualStack() {
        ItemStack stack = new ItemStack(
            org.ffp.hbm1201machine.common.missile.MissileItems.MISSILE_CUSTOM.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(ItemCustomMissile.WARHEAD, this.entityData.get(DATA_WARHEAD));
        tag.putString(ItemCustomMissile.FUSELAGE, this.entityData.get(DATA_FUSELAGE));
        tag.putString(ItemCustomMissile.THRUSTER, this.entityData.get(DATA_THRUSTER));
        tag.putString(ItemCustomMissile.STABILITY, this.entityData.get(DATA_FINS));
        return stack;
    }

    // ------------------------------------------------------------- IRadarDetectable

    /** Old custom-missile blip depends on the fuselage diameter pair. */
    private String sizeKey() {
        ItemMissilePart fuselage = part(DATA_FUSELAGE);
        if (fuselage == null) return "custom";
        ItemMissilePart.PartSize top = fuselage.top;
        ItemMissilePart.PartSize bottom = fuselage.bottom;
        if (top == ItemMissilePart.PartSize.SIZE_10
            && bottom == ItemMissilePart.PartSize.SIZE_10) return "custom10";
        if (top == ItemMissilePart.PartSize.SIZE_10
            && bottom == ItemMissilePart.PartSize.SIZE_15) return "custom1015";
        if (top == ItemMissilePart.PartSize.SIZE_15
            && bottom == ItemMissilePart.PartSize.SIZE_15) return "custom15";
        if (top == ItemMissilePart.PartSize.SIZE_15
            && bottom == ItemMissilePart.PartSize.SIZE_20) return "custom1520";
        if (top == ItemMissilePart.PartSize.SIZE_20
            && bottom == ItemMissilePart.PartSize.SIZE_20) return "custom20";
        return "custom";
    }

    @Override
    public String radarName() {
        return Component.translatable(radarNameKey()).getString();
    }

    /** The key lets a non-en_us client translate the blip locally. */
    @Override
    public String radarNameKey() {
        return "radar.target." + sizeKey();
    }

    @Override
    public int blipLevel() {
        return switch (sizeKey()) {
            case "custom10" -> RadarTarget.TIER10;
            case "custom1015" -> RadarTarget.TIER10_15;
            case "custom15" -> RadarTarget.TIER15;
            case "custom1520" -> RadarTarget.TIER15_20;
            case "custom20" -> RadarTarget.TIER20;
            default -> RadarTarget.TIER1;
        };
    }

    @Override
    public Category category() {
        return Category.MISSILE;
    }

    private ItemMissilePart part(EntityDataAccessor<String> key) {
        String name = this.entityData.get(key);
        if (name.isEmpty()) return null;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(name));
        return item instanceof ItemMissilePart part ? part : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("startX", this.startX);
        tag.putInt("startZ", this.startZ);
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        tag.putDouble("velocity", this.velocity);
        tag.putFloat("fuel", this.fuel);
        tag.putFloat("consumption", this.consumption);
        tag.putString("warhead", this.entityData.get(DATA_WARHEAD));
        tag.putString("fuselage", this.entityData.get(DATA_FUSELAGE));
        tag.putString("thruster", this.entityData.get(DATA_THRUSTER));
        tag.putString("fins", this.entityData.get(DATA_FINS));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.startX = tag.getInt("startX");
        this.startZ = tag.getInt("startZ");
        this.targetX = tag.getInt("targetX");
        this.targetZ = tag.getInt("targetZ");
        this.velocity = tag.getDouble("velocity");
        this.fuel = tag.getFloat("fuel");
        this.consumption = tag.getFloat("consumption");
        this.entityData.set(DATA_WARHEAD, tag.getString("warhead"));
        this.entityData.set(DATA_FUSELAGE, tag.getString("fuselage"));
        this.entityData.set(DATA_THRUSTER, tag.getString("thruster"));
        this.entityData.set(DATA_FINS, tag.getString("fins"));
    }
}
