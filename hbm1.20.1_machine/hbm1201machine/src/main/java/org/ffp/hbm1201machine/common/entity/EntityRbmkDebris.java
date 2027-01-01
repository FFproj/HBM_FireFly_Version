package org.ffp.hbm1201machine.common.entity;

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
import org.ffp.hbm1201machine.common.init.ModEntities;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.init.ModEffects;

/**
 * Old {@code EntityRBMKDebris}: the wreckage thrown out by a melting RBMK column.
 *
 * <p>Six types share the old sizes, lifetimes and pickup items. FUEL/GRAPHITE re-apply the old
 * radiation potion to entities within 2.5 blocks, LID punches a probabilistic 3×3×3 hole while it
 * is still moving up, and right-clicking converts a piece into its scrap item. Physics follows
 * the existing ZIRNOX debris port (vanilla collision plus the old bounce constants).</p>
 */
public class EntityRbmkDebris extends Entity {

    public enum DebrisType {
        BLANK,
        ELEMENT,
        FUEL,
        ROD,
        GRAPHITE,
        LID
    }

    private static final EntityDataAccessor<Integer> DATA_TYPE =
        SynchedEntityData.defineId(EntityRbmkDebris.class, EntityDataSerializers.INT);

    private float spin;
    private float lastSpin;

    public EntityRbmkDebris(EntityType<? extends EntityRbmkDebris> type, Level level) {
        super(type, level);
        this.spin = this.lastSpin = this.random.nextFloat() * 360.0F;
    }

    public EntityRbmkDebris(Level level, double x, double y, double z, DebrisType type) {
        this(ModEntities.RBMK_DEBRIS.get(), level);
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
            case BLANK -> EntityDimensions.scalable(0.5F, 0.5F);
            case ELEMENT -> EntityDimensions.scalable(1.0F, 1.0F);
            case FUEL, GRAPHITE -> EntityDimensions.scalable(0.25F, 0.25F);
            case ROD -> EntityDimensions.scalable(0.75F, 0.5F);
            case LID -> EntityDimensions.scalable(1.0F, 0.5F);
        };
    }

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

        // Old LID: while still moving up, carve a probabilistic 3x3x3 hole and die.
        if (type == DebrisType.LID && motion.y > 0.0D) {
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

        // Old FUEL/GRAPHITE: radiation potion (level 9/4) re-applied every tick within 2.5.
        if (type == DebrisType.FUEL || type == DebrisType.GRAPHITE) {
            int level = type == DebrisType.FUEL ? 9 : 4;
            AABB box = this.getBoundingBox().inflate(2.5D);
            for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
                ModEffects.giveRadiation(entity, 60 * 20, level);
            }
        }
    }

    private int lifetime() {
        return switch (getDebrisType()) {
            case BLANK, ELEMENT -> 3 * 60 * 20;
            case FUEL -> 10 * 60 * 20;
            case GRAPHITE -> 15 * 60 * 20;
            case LID -> 30 * 20;
            case ROD -> 60 * 20;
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
        // Separate returns: the dev-instrumented verifier rejects mixed reference types in one
        // switch expression (RegistryObject<ItemRbmkLid> vs RegistryObject<Item>).
        if (type == DebrisType.FUEL) {
            return org.ffp.hbm1201nuclear.common.init.ModItems.DEBRIS_FUEL.get();
        }
        if (type == DebrisType.GRAPHITE) {
            return org.ffp.hbm1201nuclear.common.init.ModItems.DEBRIS_GRAPHITE.get();
        }
        if (type == DebrisType.LID) {
            return ModItems.RBMK_LID.get();
        }
        return org.ffp.hbm1201nuclear.common.init.ModItems.DEBRIS_METAL.get();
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
