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
import org.ffp.hbm1201machine.common.machine.behavior.HeaterHeatexBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerHeaterHeatex}: one identifier slot + two tank gauges + cycle/delay fields. */
public class HeaterHeatexMenu extends BaseMenu {

    public static final int FLUID_ID_SLOT = 0;
    public static final int MACHINE_SLOTS = 1;

    public static final int BUTTON_AMOUNT = 0;
    public static final int BUTTON_DELAY = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final HeaterHeatexBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle outputFluid;
    private final MenuDataBuilder.Handle inputPressure;
    private final MenuDataBuilder.Handle outputPressure;
    private final MenuDataBuilder.Handle amountToCool;
    private final MenuDataBuilder.Handle tickDelay;

    public HeaterHeatexMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public HeaterHeatexMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.HEATER_HEATEX.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof HeaterHeatexBehavior heatex ? heatex : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        this.inputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.outputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.outputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.outputTank().getFluid()));
        this.inputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getPressure());
        this.outputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank().getPressure());
        this.amountToCool = builder.intValue(
            () -> behavior == null ? 0 : behavior.amountToCool());
        this.tickDelay = builder.intValue(
            () -> behavior == null ? 0 : behavior.tickDelay());
        this.data = builder.build();
        addDataSlots(data);
        addSlot(new SlotItemHandler(machineInventory, FLUID_ID_SLOT, 80, 72));
        addPlayerInventory(inventory, 122, 180);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_AMOUNT) {
            behavior.cycleAmount();
            return true;
        }
        if (id == BUTTON_DELAY) {
            behavior.cycleDelay();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < MACHINE_SLOTS
            ? moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)
            : moveItemStackTo(stack, FLUID_ID_SLOT, FLUID_ID_SLOT + 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long heat() { return longAt(data, heat.index()); }
    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    public int outputAmount() { return (int) longAt(data, outputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    @Nullable public Fluid outputFluid() { return FluidIds.byId(data.get(outputFluid.index())); }
    public int inputPressure() { return data.get(inputPressure.index()); }
    public int outputPressure() { return data.get(outputPressure.index()); }
    public int amountToCool() { return data.get(amountToCool.index()); }
    public int tickDelay() { return Math.max(1, data.get(tickDelay.index())); }
    public int capacity() { return HeaterHeatexBehavior.TANK_CAPACITY; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
