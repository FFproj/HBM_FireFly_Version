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
import org.ffp.hbm1201machine.common.machine.behavior.RtgDifurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.RtgHeat;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineDiFurnaceRTG} (176x166): inputs at (80,18)/(80,54), output at
 * (134,36), six RTG pellets in a 2x3 grid at x=22/40, player inventory at 84/142.
 */
public class RtgDifurnaceMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RtgDifurnaceBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final RtgDifurnaceBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle processing;

    public RtgDifurnaceMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RtgDifurnaceMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.RTG_DIFURNACE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RtgDifurnaceBehavior furnace ? furnace : null;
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

        addSlot(new SlotItemHandler(machineInventory, RtgDifurnaceBehavior.INPUT_UPPER, 80, 18));
        addSlot(new SlotItemHandler(machineInventory, RtgDifurnaceBehavior.INPUT_LOWER, 80, 54));
        addSlot(new OutputSlot(machineInventory, RtgDifurnaceBehavior.OUTPUT, 134, 36));
        int[] pelletX = {22, 40};
        int[] pelletY = {18, 36, 54};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                addSlot(new SlotItemHandler(machineInventory,
                    RtgDifurnaceBehavior.PELLET_START + col + row * 2,
                    pelletX[col], pelletY[row]));
            }
        }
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
            moved = moveItemStackTo(stack, RtgDifurnaceBehavior.PELLET_START,
                RtgDifurnaceBehavior.PELLET_END + 1, false);
        } else if (moveItemStackTo(stack, RtgDifurnaceBehavior.INPUT_UPPER,
                RtgDifurnaceBehavior.INPUT_UPPER + 1, false)) {
            moved = true;
        } else {
            moved = moveItemStackTo(stack, RtgDifurnaceBehavior.INPUT_LOWER,
                RtgDifurnaceBehavior.INPUT_LOWER + 1, false);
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
