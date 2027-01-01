package org.ffp.hbm1201machine.common.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.satellite.ISatChip;
import com.fireflytech.core.api.satellite.SatelliteRegistry;
import com.fireflytech.core.api.satellite.SatelliteType;
import com.fireflytech.core.common.satellite.SatelliteManager;

/**
 * Old {@code EntitySoyuz}: a 5x50 rocket that accelerates upward (0.00025/t, cap 2/t), burns
 * entities in its exhaust plume and deploys its payload above y=600.
 *
 * <p>Satellite mode launches the chip payload through {@link SatelliteManager}; cargo mode's
 * capsule is a later phase.
 */
public class EntitySoyuz extends Entity {

    private static final EntityDataAccessor<Integer> DATA_SKIN =
        SynchedEntityData.defineId(EntitySoyuz.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MODE =
        SynchedEntityData.defineId(EntitySoyuz.class, EntityDataSerializers.INT);

    private final ItemStack[] payload = new ItemStack[18];
    private double acceleration;
    private int targetX;
    private int targetZ;

    public EntitySoyuz(EntityType<? extends EntitySoyuz> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SKIN, 0);
        this.entityData.define(DATA_MODE, 0);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(5.0F, 50.0F);
    }

    public int getSkin() {
        return this.entityData.get(DATA_SKIN);
    }

    public void setSkin(int skin) {
        this.entityData.set(DATA_SKIN, skin);
    }

    public int getMode() {
        return this.entityData.get(DATA_MODE);
    }

    public void setMode(int mode) {
        this.entityData.set(DATA_MODE, mode);
    }

    public void setSat(ItemStack stack) {
        this.payload[0] = stack;
    }

    public void setPayload(Iterable<ItemStack> stacks) {
        int i = 0;
        for (ItemStack stack : stacks) {
            if (i >= this.payload.length) break;
            this.payload[i++] = stack;
        }
    }

    public void setTarget(int x, int z) {
        this.targetX = x;
        this.targetZ = z;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // The exhaust is spawned by SoyuzRenderer once per tick (the renderer is guaranteed
            // to run for every visible rocket, including far from the server particle radius).
            return;
        }
        if (this.getDeltaMovement().y < 2.0D) {
            this.acceleration += 2.5E-4D;
            this.setDeltaMovement(this.getDeltaMovement().x,
                this.getDeltaMovement().y + this.acceleration, this.getDeltaMovement().z);
        }
        this.move(MoverType.SELF, this.getDeltaMovement());

        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(
            this.getX() - 5.0D, this.getY() - 15.0D, this.getZ() - 5.0D,
            this.getX() + 5.0D, this.getY(), this.getZ() + 5.0D);
        for (Entity entity : this.level().getEntities(this, area)) {
            entity.setSecondsOnFire(15);
            entity.hurt(this.level().damageSources().inFire(), 100.0F);
        }

        if (this.getY() > 600.0D) {
            deployPayload();
            discard();
        }
    }

    private void deployPayload() {
        if (this.getMode() == 0) {
            ItemStack load = this.payload[0];
            if (load != null && !load.isEmpty() && load.getItem() instanceof ISatChip) {
                SatelliteType type = SatelliteRegistry.byItem(load.getItem());
                if (type != null) {
                    SatelliteManager.launch((ServerLevel) this.level(), type.id(),
                        ISatChip.getFreqS(load), this.getX(), this.getY(), this.getZ());
                }
            }
        } else {
            EntitySoyuzCapsule capsule = new EntitySoyuzCapsule(
                org.ffp.hbm1201machine.common.init.ModEntities.SOYUZ_CAPSULE.get(), this.level());
            capsule.setPayload(this.payload);
            capsule.setSkin(this.getSkin());
            capsule.moveTo(this.targetX + 0.5D, 600.0D, this.targetZ + 0.5D, 0.0F, 0.0F);
            this.level().addFreshEntity(capsule);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("skin", getSkin());
        tag.putInt("mode", getMode());
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        ListTag list = new ListTag();
        for (int i = 0; i < this.payload.length; i++) {
            if (this.payload[i] == null || this.payload[i].isEmpty()) continue;
            CompoundTag item = new CompoundTag();
            item.putByte("slot", (byte) i);
            this.payload[i].save(item);
            list.add(item);
        }
        tag.put("items", list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setSkin(tag.getInt("skin"));
        setMode(tag.getInt("mode"));
        this.targetX = tag.getInt("targetX");
        this.targetZ = tag.getInt("targetZ");
        ListTag list = tag.getList("items", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            int slot = item.getByte("slot");
            if (slot >= 0 && slot < this.payload.length) {
                this.payload[slot] = ItemStack.of(item);
            }
        }
    }
}
