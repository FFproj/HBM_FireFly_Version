package org.ffp.hbm1201nuclear.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.init.ModEffects;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code EntityZirnoxDebris}: six pieces of flying wreckage thrown out by a ZIRNOX meltdown.
 *
 * <p>The old class derived from a custom {@code EntityDebrisBase} that copied 1.7.10's
 * {@code moveEntity}; here the vanilla {@link #move(MoverType, Vec3)} does the collision work and
 * the old bounce constants are applied on top ({@code -0.75} horizontal, {@code -0.5} vertical,
 * {@code 0.85} ground friction). Airborne pieces spin 10° per tick.</p>
 *
 * <p>Server-side extras match the old entity: concrete/exchanger pieces carve a 3×3×3 hole when
 * they are still moving upward into a block, element/graphite pieces pulse radiation to nearby
 * living entities, and right-clicking a piece converts it into its item.</p>
 */
public class EntityZirnoxDebris extends Entity {

    public enum DebrisType {
        BLANK,
        ELEMENT,
        SHRAPNEL,
        GRAPHITE,
        CONCRETE,
        EXCHANGER
    }

    private static final EntityDataAccessor<Integer> DATA_TYPE =
        SynchedEntityData.defineId(EntityZirnoxDebris.class, EntityDataSerializers.INT);

    private float spin;
    private float lastSpin;

    public EntityZirnoxDebris(EntityType<? extends EntityZirnoxDebris> type, Level level) {
        super(type, level);
        this.spin = this.lastSpin = this.random.nextFloat() * 360.0F;
    }

    public EntityZirnoxDebris(Level level, double x, double y, double z, DebrisType type) {
        this(org.ffp.hbm1201machine.common.init.ModEntities.ZIRNOX_DEBRIS.get(), level);
        this.setPos(x, y, z);
        this.setDebrisType(type);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, 0);
    }

    public DebrisType getDebrisType() {
        int id = Math.abs(this.entityData.get(DATA_TYPE)) % DebrisType.values().length;
        return DebrisType.values()[id];
    }

    public void setDebrisType(DebrisType type) {
        this.entityData.set(DATA_TYPE, type.ordinal());
        this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (getDebrisType()) {
            case BLANK, SHRAPNEL -> EntityDimensions.scalable(0.5F, 0.5F);
            case ELEMENT, CONCRETE -> EntityDimensions.scalable(0.75F, 0.5F);
            case GRAPHITE -> EntityDimensions.scalable(0.25F, 0.25F);
            case EXCHANGER -> EntityDimensions.scalable(1.0F, 0.5F);
        };
    }

    /** Old debris could be right-clicked to pick it up. */
    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    public float getSpin(float partialTick) {
        return this.lastSpin + (this.spin - this.lastSpin) * partialTick;
    }

    @Override
    public void tick() {
        super.tick();

        this.lastSpin = this.spin;
        if (!this.onGround()) {
            this.spin += 10.0F;
            if (this.spin >= 360.0F) {
                this.spin -= 360.0F;
                this.lastSpin -= 360.0F;
            }
        }

        Vec3 motion = this.getDeltaMovement().add(0.0D, -0.04D, 0.0D);
        this.setDeltaMovement(motion);
        this.move(MoverType.SELF, motion);

        // Old EntityDebrisBase bounce: horizontal -0.75, vertical -0.5, ground friction 0.85.
        Vec3 after = this.getDeltaMovement();
        if (this.horizontalCollision) {
            this.setDeltaMovement(-motion.x * 0.75D, after.y, -motion.z * 0.75D);
        } else if (this.onGround()) {
            this.setDeltaMovement(after.x * 0.85D, -motion.y * 0.5D, after.z * 0.85D);
        }

        if (!this.level().isClientSide) {
            handleSpecial(motion);
            if (this.tickCount > lifetime() + this.getId() % 50) {
                this.discard();
            }
        }
    }

    private void handleSpecial(Vec3 motion) {
        DebrisType type = this.getDebrisType();

        // Old CONCRETE/EXCHANGER: while still moving up, punch a probabilistic 3x3x3 hole.
        if ((type == DebrisType.CONCRETE || type == DebrisType.EXCHANGER) && motion.y > 0.0D) {
            Vec3 from = this.position();
            Vec3 to = from.add(motion.scale(2.0D));
            BlockHitResult hit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos center = hit.getBlockPos();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            int rn = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                            if (rn <= 1 || this.random.nextInt(rn) == 0) {
                                this.level().removeBlock(center.offset(dx, dy, dz), false);
                            }
                        }
                    }
                }
                this.discard();
                return;
            }
        }

        // Old ELEMENT/GRAPHITE: a 60 s radiation potion (level 7/4) re-applied every tick to
        // everything within 2.5 blocks. The effect path feeds radBuf, applies hazmat attenuation
        // and only skips the dose for immune entities (8 / 5 RAD/s at those levels).
        if (type == DebrisType.ELEMENT || type == DebrisType.GRAPHITE) {
            int level = type == DebrisType.ELEMENT ? 7 : 4;
            AABB box = this.getBoundingBox().inflate(2.5D);
            for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
                ModEffects.giveRadiation(entity, 60 * 20, level);
            }
        }
    }

    /** Old {@code getLifetime()} values, in ticks. */
    private int lifetime() {
        return switch (getDebrisType()) {
            case BLANK -> 3 * 60 * 20;
            case ELEMENT -> 10 * 60 * 20;
            case SHRAPNEL, GRAPHITE -> 15 * 60 * 20;
            case CONCRETE, EXCHANGER -> 60 * 20;
        };
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = new ItemStack(pickupItem(getDebrisType()));
        if (player.getInventory().add(stack)) {
            this.discard();
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public static net.minecraft.world.item.Item pickupItem(DebrisType type) {
        return switch (type) {
            case BLANK -> ModItems.DEBRIS_METAL.get();
            case ELEMENT -> ModItems.DEBRIS_ELEMENT.get();
            case SHRAPNEL -> ModItems.DEBRIS_SHRAPNEL.get();
            case GRAPHITE -> ModItems.DEBRIS_GRAPHITE.get();
            case CONCRETE -> ModItems.DEBRIS_CONCRETE.get();
            case EXCHANGER -> ModItems.DEBRIS_EXCHANGER.get();
        };
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("debtype", this.entityData.get(DATA_TYPE));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_TYPE, tag.getInt("debtype"));
    }
}
