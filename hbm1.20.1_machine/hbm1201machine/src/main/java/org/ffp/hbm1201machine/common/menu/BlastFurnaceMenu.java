package org.ffp.hbm1201machine.common.menu;

import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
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
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.BlastFurnaceBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the NT blast furnace: fuel, two inputs, one output, airblast and flue gas gauges. */
public class BlastFurnaceMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = BlastFurnaceBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final BlastFurnaceBehavior behavior;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle fuel;
    private final MenuDataBuilder.Handle processing;
    private final MenuDataBuilder.Handle airblast;
    private final MenuDataBuilder.Handle flue;

    public BlastFurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public BlastFurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.BLAST_FURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof BlastFurnaceBehavior furnace ? furnace : null;
        IItemHandler machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(BlastFurnaceBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.fuel = builder.intValue(() -> behavior == null ? 0 : behavior.fuel());
        this.processing = builder.intValue(
            () -> behavior != null && behavior.isProcessing() ? 1 : 0);
        this.airblast = builder.intValue(
            () -> behavior == null ? 0 : behavior.airblastTank().getAmount());
        this.flue = builder.intValue(
            () -> behavior == null ? 0 : behavior.flueTank().getAmount());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerBlastFurnace slots: fuel (80,81), two inputs (80,27)/(80,45), outputs
        // (134,72)/(134,90). The port has a single output slot at the first old output position.
        addSlot(new SlotItemHandler(machineInventory, BlastFurnaceBehavior.FUEL, 80, 81));
        addSlot(new SlotItemHandler(machineInventory, BlastFurnaceBehavior.INPUT_UPPER, 80, 27));
        addSlot(new SlotItemHandler(machineInventory, BlastFurnaceBehavior.INPUT_LOWER, 80, 45));
        addSlot(new OutputSlot(machineInventory, BlastFurnaceBehavior.OUTPUT, 134, 72));
        addPlayerInventory(inventory, 140);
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
        } else if (BlastFurnaceBehavior.fuelValue(stack) > 0) {
            moved = moveItemStackTo(stack, BlastFurnaceBehavior.FUEL,
                BlastFurnaceBehavior.FUEL + 1, false);
        } else if (moveItemStackTo(stack, BlastFurnaceBehavior.INPUT_UPPER,
                BlastFurnaceBehavior.INPUT_UPPER + 1, false)) {
            moved = true;
        } else {
            moved = moveItemStackTo(stack, BlastFurnaceBehavior.INPUT_LOWER,
                BlastFurnaceBehavior.INPUT_LOWER + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int fuel() {
        return data.get(fuel.index());
    }

    public boolean isProcessing() {
        return data.get(processing.index()) != 0;
    }

    public int airblast() {
        return data.get(airblast.index());
    }

    public int flue() {
        return data.get(flue.index());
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
