package org.ffp.hbm1201machine.common.machine.behavior;

import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.KeyPinItem;
import org.ffp.hbm1201machine.common.menu.KeyForgeMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Locksmith table, ported from old {@code TileEntityMachineKeyForge}: slot 0 copies its pin code
 * into slot 1 every tick; slot 2 gets a random 100..999 code. Only transferable key items take
 * part, so the counterfeit key is ignored.
 */
public final class KeyForgeBehavior implements MachineBehavior {

    public static final String MACHINE = "machine_keyforge";

    public static final int SLOT_COUNT = 3;
    public static final int SOURCE_SLOT = 0;
    public static final int TARGET_SLOT = 1;
    public static final int RANDOM_SLOT = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof KeyPinItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        boolean changed = false;
        ItemStack source = inventory.getStackInSlot(SOURCE_SLOT);
        ItemStack target = inventory.getStackInSlot(TARGET_SLOT);
        if (transferable(source) && transferable(target)) {
            int pins = KeyPinItem.getPins(source);
            if (pins != KeyPinItem.getPins(target)) {
                KeyPinItem.setPins(target, pins);
                changed = true;
            }
        }

        ItemStack random = inventory.getStackInSlot(RANDOM_SLOT);
        if (transferable(random)) {
            int pins = level.random.nextInt(900) + 100;
            if (pins != KeyPinItem.getPins(random)) {
                KeyPinItem.setPins(random, pins);
                changed = true;
            }
        }

        if (changed || dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private static boolean transferable(ItemStack stack) {
        return stack.getItem() instanceof KeyPinItem key && key.canTransfer();
    }

    @Override
    public IItemHandler itemHandler() {
        return inventory;
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory,
                                            MachineHost be) {
        return new KeyForgeMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
    }
}
