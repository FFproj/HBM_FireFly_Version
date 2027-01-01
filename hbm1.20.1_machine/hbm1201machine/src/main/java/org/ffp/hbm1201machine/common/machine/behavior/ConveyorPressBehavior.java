package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.entity.EntityMovingItem;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.ffp.hbm1201resource.common.item.StampType;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code TileEntityConveyorPress}: a 1x3 press that stamps moving items passing over its top.
 * Slot 0 holds a stamp; each press costs 100 FE and wears the stamp once.
 *
 * <p>Compared with 1.0.27 the item is processed on the visible top surface (the old machine
 * processed items inside its dummy shell); the press animation is not rendered yet.
 */
public final class ConveyorPressBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_conveyor_press";
    public static final int SLOT_STAMP = 0;
    public static final int USAGE = 100;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof LegacyStampItem;
        }
    };

    private int cooldown;

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Nullable
    private StampType stampType() {
        ItemStack stamp = inventory.getStackInSlot(SLOT_STAMP);
        return stamp.getItem() instanceof LegacyStampItem item ? item.stampType() : null;
    }

    @Override
    public void serverTick(MachineHost be) {
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        StampType type = stampType();
        if (type == null || be.getEnergyStoredLong() < USAGE) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        AABB area = new AABB(pos.getX(), pos.getY() + 2.0D, pos.getZ(),
            pos.getX() + 1.0D, pos.getY() + 3.25D, pos.getZ() + 1.0D);
        for (EntityMovingItem item : level.getEntitiesOfClass(EntityMovingItem.class, area)) {
            ItemStack stack = item.getItemStack();
            if (stack.getCount() != 1) {
                continue;
            }
            PressRecipe recipe = PressRecipe.find(level, stack, type);
            if (recipe == null) {
                continue;
            }
            be.extractEnergyLong(USAGE);
            ItemStack result = recipe.assemble(null, level.registryAccess());
            item.setItemStack(result);
            ItemStack stamp = inventory.getStackInSlot(SLOT_STAMP);
            if (LegacyStampItem.wear(stamp)) {
                inventory.setStackInSlot(SLOT_STAMP, ItemStack.EMPTY);
            } else {
                inventory.setStackInSlot(SLOT_STAMP, stamp);
            }
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 0.8F);
            cooldown = 10;
            be.setChanged();
            return;
        }
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public void load(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    @Override
    public void save(net.minecraft.nbt.CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }
}
