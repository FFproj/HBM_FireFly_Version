package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.SilexBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerSILEX}: input (80,12), identifier (8,24), container pair (26/44,24),
 * output (116,90) and a 2x3 queue (134/152, 72/90/108); player inventory at 140/198.
 * GUI 176x222.
 */
public class SilexMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = SilexBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final SilexBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle currentFill;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle mode;

    public SilexMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SilexMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SILEX.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SilexBehavior silex ? silex : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.currentFill = builder.intValue(() -> behavior == null ? 0 : behavior.currentFill());
        this.tankAmount = builder.intValue(() -> behavior == null ? 0 : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidKey(behavior.tank().getFluid()));
        this.mode = builder.intValue(
            () -> behavior == null ? 0 : behavior.displayMode().ordinal());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, SilexBehavior.INPUT, 80, 12));
        addSlot(new SlotItemHandler(machineInventory, SilexBehavior.IDENTIFIER_SLOT, 8, 24));
        addSlot(new SlotItemHandler(machineInventory, SilexBehavior.CONTAINER_IN, 26, 24));
        addSlot(new TakeOnlySlot(machineInventory, SilexBehavior.CONTAINER_OUT, 44, 24));
        addSlot(new TakeOnlySlot(machineInventory, SilexBehavior.OUTPUT, 116, 90));
        addSlot(new TakeOnlySlot(machineInventory, 5, 134, 72));
        addSlot(new TakeOnlySlot(machineInventory, 6, 152, 72));
        addSlot(new TakeOnlySlot(machineInventory, 7, 134, 90));
        addSlot(new TakeOnlySlot(machineInventory, 8, 152, 90));
        addSlot(new TakeOnlySlot(machineInventory, 9, 134, 108));
        addSlot(new TakeOnlySlot(machineInventory, 10, 152, 108));
        addPlayerInventory(inventory, 140, 198);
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
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, SilexBehavior.IDENTIFIER_SLOT,
                SilexBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (net.minecraftforge.fluids.FluidUtil.getFluidContained(stack).isPresent()) {
            moved = moveItemStackTo(stack, SilexBehavior.CONTAINER_IN,
                SilexBehavior.CONTAINER_IN + 1, false);
        } else {
            moved = moveItemStackTo(stack, SilexBehavior.INPUT, SilexBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public int progress() { return data.get(progress.index()); }
    public int currentFill() { return data.get(currentFill.index()); }
    public int tankAmount() { return data.get(tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public int modeOrdinal() { return data.get(mode.index()); }

    private static int fluidKey(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

    private static final class TakeOnlySlot extends SlotItemHandler {
        private TakeOnlySlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
