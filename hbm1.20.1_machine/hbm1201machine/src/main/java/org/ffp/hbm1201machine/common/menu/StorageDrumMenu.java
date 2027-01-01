package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.StorageDrumBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerStorageDrum}: a 6x6 grid at (35,24) with the corners cut off by the
 * diamond condition, leaving 24 slots; GUI 176x234. The slot backgrounds in gui_drum.png are
 * drawn in that diamond shape, so a plain 4x6 grid does not line up with them.
 */
public class StorageDrumMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = StorageDrumBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final StorageDrumBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle liquid;
    private final MenuDataBuilder.Handle gas;

    public StorageDrumMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public StorageDrumMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.STORAGE_DRUM.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof StorageDrumBehavior drum ? drum : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.liquid = builder.intValue(
            () -> behavior == null ? 0 : behavior.liquidTank().getAmount());
        this.gas = builder.intValue(
            () -> behavior == null ? 0 : behavior.gasTank().getAmount());
        this.data = builder.build();
        addDataSlots(data);

        // Exact old ContainerStorageDrum loop: 6x6 minus the diamond corners = 24 slots.
        int index = 0;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 6; col++) {
                if (col + row > 1 && col + row < 9
                    && 5 - col + row > 1 && col + 5 - row > 1) {
                    addSlot(new SlotItemHandler(machineInventory, index,
                        35 + col * 18, 24 + row * 18));
                    index++;
                }
            }
        }
        addPlayerInventory(inventory, 152, 210);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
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

    public int liquid() { return data.get(liquid.index()); }
    public int gas() { return data.get(gas.index()); }
}
