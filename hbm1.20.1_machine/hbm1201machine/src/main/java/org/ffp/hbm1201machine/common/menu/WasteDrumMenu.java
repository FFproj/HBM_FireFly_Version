package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.WasteDrumBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerWasteDrum}: 12 slots in a 2/4/4/2 layout, player inventory at 107/165.
 * GUI 176x189; no bars or buttons.
 */
public class WasteDrumMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = WasteDrumBehavior.SLOT_COUNT;

    private static final int[][] SLOT_POS = {
        {71, 21}, {89, 21},
        {53, 39}, {71, 39}, {89, 39}, {107, 39},
        {53, 57}, {71, 57}, {89, 57}, {107, 57},
        {71, 75}, {89, 75}
    };

    private final MachineBlockEntity be;
    @Nullable
    private final WasteDrumBehavior behavior;
    private final IItemHandler machineInventory;

    public WasteDrumMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public WasteDrumMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.WASTE_DRUM.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof WasteDrumBehavior drum ? drum : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        for (int i = 0; i < MACHINE_SLOTS; i++) {
            addSlot(new SlotItemHandler(machineInventory, i, SLOT_POS[i][0], SLOT_POS[i][1]));
        }
        addPlayerInventory(inventory, 107, 165);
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
}
