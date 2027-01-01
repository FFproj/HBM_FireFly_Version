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
import org.ffp.hbm1201machine.common.machine.behavior.DifurnaceBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the blast furnace (old {@code ContainerDiFurnace}: 4 slots, 176x166). */
public class DifurnaceMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = DifurnaceBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final DifurnaceBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle fuel;
    private final MenuDataBuilder.Handle processing;

    public DifurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public DifurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.DIFURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof DifurnaceBehavior furnace ? furnace : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(DifurnaceBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.fuel = builder.intValue(() -> behavior == null ? 0 : behavior.fuel());
        this.processing = builder.intValue(
            () -> behavior != null && behavior.isProcessing() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerDiFurnace coordinates.
        addSlot(new SlotItemHandler(machineInventory, DifurnaceBehavior.INPUT_UPPER, 80, 18));
        addSlot(new SlotItemHandler(machineInventory, DifurnaceBehavior.INPUT_LOWER, 80, 54));
        addSlot(new SlotItemHandler(machineInventory, DifurnaceBehavior.FUEL, 8, 36));
        addSlot(new OutputSlot(machineInventory, DifurnaceBehavior.OUTPUT, 134, 36));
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
        } else if (DifurnaceBehavior.fuelValue(stack) > 0) {
            moved = moveItemStackTo(stack, DifurnaceBehavior.FUEL,
                DifurnaceBehavior.FUEL + 1, false);
        } else if (moveItemStackTo(stack, DifurnaceBehavior.INPUT_UPPER,
                DifurnaceBehavior.INPUT_UPPER + 1, false)) {
            moved = true;
        } else {
            moved = moveItemStackTo(stack, DifurnaceBehavior.INPUT_LOWER,
                DifurnaceBehavior.INPUT_LOWER + 1, false);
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
