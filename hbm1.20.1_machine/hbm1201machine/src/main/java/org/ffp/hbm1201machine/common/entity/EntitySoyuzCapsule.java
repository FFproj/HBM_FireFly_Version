package org.ffp.hbm1201machine.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.machine.behavior.SoyuzCapsuleBehavior;

/** Old {@code EntitySoyuzCapsule}: falls at up to -0.2/t and turns into a capsule block on impact. */
public class EntitySoyuzCapsule extends Entity {

    /**
     * 18 cargo slots. 1.7.10 allowed null slots; {@code ItemStackHandler} does not
     * ({@code NonNullList} rejects null), so the array starts empty rather than null — otherwise a
     * capsule spawned without a payload (/summon, or a launcher that only sets some slots) crashes
     * on landing.
     */
    private final ItemStack[] payload = new ItemStack[18];
    private int skin;

    public EntitySoyuzCapsule(EntityType<? extends EntitySoyuzCapsule> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        java.util.Arrays.fill(this.payload, ItemStack.EMPTY);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(2.0F, 2.0F);
    }

    public void setPayload(ItemStack[] stacks) {
        for (int i = 0; i < this.payload.length; i++) {
            ItemStack stack = i < stacks.length ? stacks[i] : ItemStack.EMPTY;
            this.payload[i] = stack == null ? ItemStack.EMPTY : stack;
        }
    }

    public void setSkin(int skin) {
        this.skin = skin;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.getDeltaMovement().y > -0.2D) {
            this.setDeltaMovement(this.getDeltaMovement().x,
                this.getDeltaMovement().y - 0.02D, this.getDeltaMovement().z);
        }
        if (this.getY() > 600.0D) {
            this.setPos(this.getX(), 600.0D, this.getZ());
        }
        this.move(MoverType.SELF, this.getDeltaMovement());

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (!this.level().getBlockState(pos).isAir()) {
            this.discard();
            this.level().setBlockAndUpdate(pos.above(), ModBlocks.MACHINES.get("soyuz_capsule").get()
                .defaultBlockState());
            if (this.level().getBlockEntity(pos.above()) instanceof MachineBlockEntity be
                && be.behavior() instanceof SoyuzCapsuleBehavior capsule) {
                for (int i = 0; i < this.payload.length; i++) {
                    // Old NBT / older saves can still carry a null slot; the handler rejects null.
                    ItemStack stack = this.payload[i];
                    capsule.inventory().setStackInSlot(i, stack == null ? ItemStack.EMPTY : stack);
                }
                ItemStack display = new ItemStack(ModItems.MISSILE_SOYUZ.get());
                if (display.getItem() instanceof org.ffp.hbm1201machine.common.item.SoyuzItem) {
                    org.ffp.hbm1201machine.common.item.SoyuzItem.setSkin(display, this.skin);
                }
                capsule.inventory().setStackInSlot(18, display);
                be.setChanged();
            }
        }
    }

    /** Old {@code isInRangeToRenderDist(distance < 500000)}: keep the falling capsule visible. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 500_000.0D;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("soyuz", skin);
        ListTag list = new ListTag();
        for (int i = 0; i < payload.length; i++) {
            if (payload[i] == null || payload[i].isEmpty()) continue;
            CompoundTag item = new CompoundTag();
            item.putByte("slot", (byte) i);
            payload[i].save(item);
            list.add(item);
        }
        tag.put("items", list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        skin = tag.getInt("soyuz");
        ListTag list = tag.getList("items", CompoundTag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            int slot = item.getByte("slot");
            if (slot >= 0 && slot < payload.length) {
                payload[slot] = ItemStack.of(item);
            }
        }
    }
}
