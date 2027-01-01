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
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceBrickBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the brick furnace (old {@code ContainerFurnaceBrick}: 4 slots, 176x166). */
public class FurnaceBrickMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = FurnaceBrickBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final FurnaceBrickBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle burn;
    private final MenuDataBuilder.Handle maxBurn;
    private final MenuDataBuilder.Handle smelting;

    public FurnaceBrickMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FurnaceBrickMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.FURNACE_BRICK.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof FurnaceBrickBehavior brick ? brick : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(FurnaceBrickBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.burn = builder.intValue(() -> behavior == null ? 0 : behavior.burnTime());
        this.maxBurn = builder.intValue(() -> behavior == null ? 0 : behavior.maxBurnTime());
        this.smelting = builder.intValue(
            () -> behavior != null && behavior.isSmelting() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerFurnaceBrick coordinates.
        addSlot(new SlotItemHandler(machineInventory, FurnaceBrickBehavior.INPUT, 62, 35));
        addSlot(new SlotItemHandler(machineInventory, FurnaceBrickBehavior.FUEL, 35, 17));
        addSlot(new OutputSlot(machineInventory, FurnaceBrickBehavior.OUTPUT, 116, 35));
        addSlot(new OutputSlot(machineInventory, FurnaceBrickBehavior.ASH, 35, 53));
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
        } else if (FurnaceBrickBehavior.isFuel(stack)) {
            moved = moveItemStackTo(stack, FurnaceBrickBehavior.FUEL, FurnaceBrickBehavior.FUEL + 1, false);
        } else {
            moved = moveItemStackTo(stack, FurnaceBrickBehavior.INPUT, FurnaceBrickBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int burnTime() {
        return data.get(burn.index());
    }

    public int maxBurnTime() {
        return Math.max(1, data.get(maxBurn.index()));
    }

    public boolean isSmelting() {
        return data.get(smelting.index()) != 0;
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
