package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.SatLinkerBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineSatLinker}: three chips at 44/80/116, 176x166 panel. */
public class SatLinkerMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = SatLinkerBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final SatLinkerBehavior behavior;
    private final IItemHandler machineInventory;

    public SatLinkerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SatLinkerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SAT_LINKER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SatLinkerBehavior linker ? linker : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(SatLinkerBehavior.SLOT_COUNT);
        addSlot(new SlotItemHandler(machineInventory, 0, 44, 35));
        addSlot(new SlotItemHandler(machineInventory, 1, 80, 35));
        addSlot(new SlotItemHandler(machineInventory, 2, 116, 35));
        addPlayerInventory(inventory);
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
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
