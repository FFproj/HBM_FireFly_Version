package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.rbmk.RbmkStorageBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 176x186 RBMK storage GUI: 12 rod slots in the old 4-column x 3-row layout. */
public class RbmkStorageMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RbmkStorageBlockEntity.SLOTS;
    private static final int GRID_X = 32;
    private static final int GRID_Y = 29;

    private final RbmkStorageBlockEntity be;

    public RbmkStorageMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (RbmkStorageBlockEntity) inventory.player.level()
                .getBlockEntity(buf.readBlockPos()));
    }

    public RbmkStorageMenu(int windowId, Inventory inventory,
                           @Nullable RbmkStorageBlockEntity be) {
        super(ModMenus.RBMK_STORAGE.get(), windowId);
        this.be = be;
        if (be != null) {
            // Old ContainerRBMKStorage: slot i + j * 3 at (32 + 32j, 29 + 16i),
            // with i = row (3 rows) and j = column (4 columns).
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 4; col++) {
                    addSlot(new SlotItemHandler(be.inventory(), row + col * 3,
                        GRID_X + col * 32, GRID_Y + row * 16));
                }
            }
        }
        addPlayerInventory(inventory, 104, 162);
    }

    @Override
    public boolean stillValid(Player player) {
        return RbmkMenuReach.stillValid(player, be);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, MACHINE_SLOTS, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
