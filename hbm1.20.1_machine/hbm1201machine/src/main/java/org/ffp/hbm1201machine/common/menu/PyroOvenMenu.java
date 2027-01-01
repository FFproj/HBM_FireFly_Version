package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.PyroOvenBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the pyrolysis oven (old {@code ContainerPyroOven}: 6 slots, 176x204). */
public class PyroOvenMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = PyroOvenBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final PyroOvenBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle consumption;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle outputFluid;

    public PyroOvenMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public PyroOvenMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.PYROOVEN.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof PyroOvenBehavior oven ? oven : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(PyroOvenBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(
            () -> behavior == null ? 0 : Math.max(1, behavior.duration()));
        this.consumption = builder.intValue(() -> behavior == null ? 0 : behavior.consumption());
        this.inputAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(() -> fluidId(behavior == null ? null : behavior.inputTank().getFluid()));
        this.outputAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank().getAmount());
        this.outputFluid = builder.intValue(() -> fluidId(behavior == null ? null : behavior.outputTank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerPyroOven coordinates.
        addSlot(new SlotItemHandler(machineInventory, PyroOvenBehavior.BATTERY, 152, 72));
        addSlot(new SlotItemHandler(machineInventory, PyroOvenBehavior.INPUT, 35, 45));
        addSlot(new OutputSlot(machineInventory, PyroOvenBehavior.OUTPUT, 89, 45));
        addSlot(new SlotItemHandler(machineInventory, PyroOvenBehavior.IDENTIFIER, 8, 72));
        addSlot(new SlotItemHandler(machineInventory, PyroOvenBehavior.UPGRADE_A, 71, 72));
        addSlot(new SlotItemHandler(machineInventory, PyroOvenBehavior.UPGRADE_B, 89, 72));
        addPlayerInventory(inventory, 122, 180);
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, PyroOvenBehavior.BATTERY,
                PyroOvenBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, PyroOvenBehavior.IDENTIFIER,
                PyroOvenBehavior.IDENTIFIER + 1, false);
        } else if (stack.getItem() instanceof UpgradeItem) {
            moved = moveItemStackTo(stack, PyroOvenBehavior.UPGRADE_A,
                PyroOvenBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, PyroOvenBehavior.INPUT,
                PyroOvenBehavior.INPUT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() {
        return longAt(data, power.index());
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int processTime() {
        return Math.max(1, data.get(processTime.index()));
    }

    public int consumption() {
        return data.get(consumption.index());
    }

    public int inputAmount() {
        return data.get(inputAmount.index());
    }

    @Nullable
    public Fluid inputFluid() {
        return FluidIds.byId(data.get(inputFluid.index()));
    }

    public int outputAmount() {
        return data.get(outputAmount.index());
    }

    @Nullable
    public Fluid outputFluid() {
        return FluidIds.byId(data.get(outputFluid.index()));
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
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
