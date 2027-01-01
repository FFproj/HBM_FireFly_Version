package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.conveyor.IConveyorItem;
import org.ffp.hbm1201machine.common.conveyor.IEnterableBlock;

/** Old {@code EntityMovingItem}: one item stack riding a conveyor. */
public class EntityMovingItem extends EntityMovingConveyorObject implements IConveyorItem {

    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
        SynchedEntityData.defineId(EntityMovingItem.class, EntityDataSerializers.ITEM_STACK);

    public EntityMovingItem(EntityType<? extends EntityMovingItem> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, ItemStack.EMPTY);
    }

    public void setItemStack(ItemStack stack) {
        this.entityData.set(DATA_ITEM, stack.copy());
    }

    @Override
    public ItemStack getItemStack() {
        return this.entityData.get(DATA_ITEM);
    }

    @Override
    protected void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir) {
        if (isRemoved()) {
            return;
        }
        if (enterable.canItemEnter(level(), pos, dir, this)) {
            enterable.onItemEnter(level(), pos, dir, this);
            discard();
        }
    }

    @Override
    protected boolean onLeaveConveyor() {
        if (!level().isClientSide) {
            ItemEntity item = new ItemEntity(level(), getX() + getDeltaMovement().x * 2,
                getY() + getDeltaMovement().y * 2, getZ() + getDeltaMovement().z * 2,
                getItemStack().copy());
            item.setDeltaMovement(getDeltaMovement().x * 2, 0.1D, getDeltaMovement().z * 2);
            level().addFreshEntity(item);
        }
        discard();
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide && !isRemoved()) {
            if (player.getInventory().add(getItemStack().copy())) {
                player.getInventory().setChanged();
                discard();
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved()) {
            ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), getItemStack().copy());
            level().addFreshEntity(item);
            discard();
        }
        return true;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        CompoundTag item = new CompoundTag();
        getItemStack().save(item);
        tag.put("Item", item);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = ItemStack.of(tag.getCompound("Item"));
        setItemStack(stack);
        if (stack.isEmpty()) {
            discard();
        }
    }
}
