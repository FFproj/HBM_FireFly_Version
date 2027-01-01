package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/**
 * Old {@code EntityMinerRocket}: the cargo lander spawned by a sat dock at y=300.
 *
 * <ul>
 *   <li>mode 0 (descend): falls at 0.75/t; lands on a {@code sat_dock} block and switches to mode 1;</li>
 *   <li>mode 1 (landed): waits 100 ticks, then switches to mode 2;</li>
 *   <li>mode 2 (ascend): rises at 1/t and is discarded above y=300;</li>
 *   <li>a descending/ascending rocket that runs into a non-air block explodes (10).</li>
 * </ul>
 */
public class EntityMinerRocket extends Entity {

    public static final int MODE_DESCEND = 0;
    public static final int MODE_LANDED = 1;
    public static final int MODE_ASCEND = 2;

    private static final EntityDataAccessor<Integer> DATA_MODE =
        SynchedEntityData.defineId(EntityMinerRocket.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FREQ =
        SynchedEntityData.defineId(EntityMinerRocket.class, EntityDataSerializers.INT);

    /** Ticks spent landed (old {@code timer}). */
    public int timer;

    public EntityMinerRocket(EntityType<? extends EntityMinerRocket> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_MODE, MODE_DESCEND);
        this.entityData.define(DATA_FREQ, 0);
    }

    public int getMode() {
        return this.entityData.get(DATA_MODE);
    }

    public void setMode(int mode) {
        this.entityData.set(DATA_MODE, mode);
    }

    public int getFreq() {
        return this.entityData.get(DATA_FREQ);
    }

    public void setFreq(int freq) {
        this.entityData.set(DATA_FREQ, freq);
    }

    @Override
    public void tick() {
        super.tick();
        int mode = getMode();

        if (mode == MODE_DESCEND) {
            this.setDeltaMovement(0.0D, -0.75D, 0.0D);
        } else if (mode == MODE_ASCEND) {
            this.setDeltaMovement(0.0D, 1.0D, 0.0D);
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.move(MoverType.SELF, this.getDeltaMovement());

        if (mode == MODE_DESCEND) {
            BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
            if (this.level().getBlockState(pos).is(ModBlocks.MACHINES.get("sat_dock").get())) {
                this.setMode(MODE_LANDED);
                this.setDeltaMovement(Vec3.ZERO);
                this.setPos(this.getX(), pos.getY() + 0.75D, this.getZ());
            }
        } else {
            BlockPos above = BlockPos.containing(this.getX(), this.getY() + 1.0D, this.getZ());
            if (!this.level().getBlockState(above).isAir() && mode != MODE_LANDED && !this.level().isClientSide) {
                this.discard();
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F, true,
                    Level.ExplosionInteraction.TNT);
            }
        }

        if (mode == MODE_LANDED) {
            this.timer++;
            if (this.timer > 100) {
                this.setMode(MODE_ASCEND);
            }
        }

        if (mode == MODE_ASCEND && this.getY() > 300.0D) {
            this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("mode", getMode());
        tag.putInt("sat", getFreq());
        tag.putInt("timer", this.timer);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setMode(tag.getInt("mode"));
        setFreq(tag.getInt("sat"));
        this.timer = tag.getInt("timer");
    }
}
