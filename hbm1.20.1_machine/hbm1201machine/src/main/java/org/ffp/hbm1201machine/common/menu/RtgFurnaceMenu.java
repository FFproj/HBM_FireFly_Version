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
import org.ffp.hbm1201machine.common.machine.behavior.RtgFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RtgHeat;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerRtgFurnace} (176x166): input at (56,17), three pellets at y=53,
 * output at (116,35), player inventory at 84/142.
 */
public class RtgFurnaceMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RtgFurnaceBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RtgFurnaceBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle processing;

    public RtgFurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RtgFurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RTG_FURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RtgFurnaceBehavior furnace ? furnace : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.heat = builder.intValue(() -> behavior == null ? 0 : behavior.heat());
        this.processing = builder.intValue(
            () -> behavior != null && behavior.isProcessing() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, RtgFurnaceBehavior.INPUT, 56, 17));
        addSlot(new SlotItemHandler(machineInventory, RtgFurnaceBehavior.PELLET_START, 38, 53));
        addSlot(new SlotItemHandler(machineInventory, RtgFurnaceBehavior.PELLET_START + 1, 56, 53));
        addSlot(new SlotItemHandler(machineInventory, RtgFurnaceBehavior.PELLET_START + 2, 74, 53));
        addSlot(new OutputSlot(machineInventory, RtgFurnaceBehavior.OUTPUT, 116, 35));
        addPlayerInventory(inventory, 84, 142);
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
        } else if (RtgHeat.isPellet(stack)) {
            moved = moveItemStackTo(stack, RtgFurnaceBehavior.PELLET_START,
                RtgFurnaceBehavior.PELLET_START + 3, false);
        } else {
            moved = moveItemStackTo(stack, RtgFurnaceBehavior.INPUT,
                RtgFurnaceBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int heat() {
        return data.get(heat.index());
    }

    public boolean isProcessing() {
        return data.get(processing.index()) != 0;
    }

    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
