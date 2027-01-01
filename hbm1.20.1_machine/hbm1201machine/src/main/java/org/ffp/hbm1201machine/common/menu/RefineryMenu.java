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
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.RefineryBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineRefinery}: 13 slots, five tank gauges, energy and sulfur. */
public class RefineryMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = RefineryBehavior.SLOT_COUNT;

    private static final int OUTPUT_COUNT = 4;

    private final MachineBlockEntity be;
    @Nullable
    private final RefineryBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle inputPressure;
    private final MenuDataBuilder.Handle[] outputAmount = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle[] outputFluid = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle[] outputPressure = new MenuDataBuilder.Handle[OUTPUT_COUNT];
    private final MenuDataBuilder.Handle sulfur;
    private final MenuDataBuilder.Handle running;

    public RefineryMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public RefineryMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.REFINERY.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof RefineryBehavior refinery ? refinery : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.inputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.inputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getPressure());
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            final int out = i;
            this.outputAmount[i] = builder.longValue(
                () -> behavior == null ? 0L : behavior.outputTank(out).getAmount());
            this.outputFluid[i] = builder.intValue(
                () -> behavior == null ? -1 : fluidId(behavior.outputTank(out).getFluid()));
            this.outputPressure[i] = builder.intValue(
                () -> behavior == null ? 0 : behavior.outputTank(out).getPressure());
        }
        this.sulfur = builder.intValue(() -> behavior == null ? 0 : behavior.sulfur());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, RefineryBehavior.BATTERY_SLOT, 158, 108));
        addSlot(new SlotItemHandler(machineInventory, RefineryBehavior.INPUT_CANISTER_SLOT, 12, 90));
        addSlot(new SlotItemHandler(machineInventory, RefineryBehavior.INPUT_CANISTER_OUT, 12, 108));
        addSlot(new SlotItemHandler(machineInventory, 3, 64, 90));
        addSlot(new SlotItemHandler(machineInventory, 4, 64, 108));
        addSlot(new SlotItemHandler(machineInventory, 5, 82, 90));
        addSlot(new SlotItemHandler(machineInventory, 6, 82, 108));
        addSlot(new SlotItemHandler(machineInventory, 7, 100, 90));
        addSlot(new SlotItemHandler(machineInventory, 8, 100, 108));
        addSlot(new SlotItemHandler(machineInventory, 9, 118, 90));
        addSlot(new SlotItemHandler(machineInventory, 10, 118, 108));
        addSlot(new SlotItemHandler(machineInventory, RefineryBehavior.SOLID_SLOT, 38, 90));
        addSlot(new SlotItemHandler(machineInventory, RefineryBehavior.FLUID_ID_SLOT, 38, 108));
        addPlayerInventoryAt(inventory, 11, 158);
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
            moved = moveItemStackTo(stack, RefineryBehavior.BATTERY_SLOT,
                RefineryBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, RefineryBehavior.FLUID_ID_SLOT,
                RefineryBehavior.FLUID_ID_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, 1, RefineryBehavior.FLUID_ID_SLOT, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int inputPressure() { return data.get(inputPressure.index()); }
    public int outputAmount(int index) { return (int) longAt(data, outputAmount[index].index()); }
    @Nullable public Fluid outputFluid(int index) {
        return FluidIds.byId(data.get(outputFluid[index].index()));
    }
    public int outputPressure(int index) { return data.get(outputPressure[index].index()); }
    public int sulfur() { return data.get(sulfur.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
