package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkReactorView;
import com.fireflytech.core.api.rbmk.RbmkTickContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.menu.RbmkStorageMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Old {@code TileEntityRBMKStorage}: twelve fuel-rod slots, compacted every ten ticks. */
public class RbmkStorageBlockEntity extends RbmkColumnBlockEntity
    implements MenuProvider {

    public static final int SLOTS = 12;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof ItemRbmkFuelRod;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private int compactTimer;

    public RbmkStorageBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Override
    public void onReactorTick(RbmkReactorView view, RbmkTickContext context) {
        super.onReactorTick(view, context);
        if (level == null || level.isClientSide) return;
        if (++compactTimer < 10) return;
        compactTimer = 0;

        // Compact fully, not one slot per cycle: rods always end up at the lowest free slot.
        boolean moved;
        do {
            moved = false;
            for (int slot = 0; slot < SLOTS - 1; slot++) {
                if (inventory.getStackInSlot(slot).isEmpty()
                    && !inventory.getStackInSlot(slot + 1).isEmpty()) {
                    inventory.setStackInSlot(slot, inventory.getStackInSlot(slot + 1));
                    inventory.setStackInSlot(slot + 1, ItemStack.EMPTY);
                    moved = true;
                }
            }
        } while (moved);
    }

    public void dropContents() {
        if (level == null) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, inventory.getSlotLimit(slot), false);
            if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("rbmkStorageItems", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("rbmkStorageItems")) {
            inventory.deserializeNBT(tag.getCompound("rbmkStorageItems"));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm1201machine.rbmk_storage");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkStorageMenu(id, inventory, this);
    }
}
