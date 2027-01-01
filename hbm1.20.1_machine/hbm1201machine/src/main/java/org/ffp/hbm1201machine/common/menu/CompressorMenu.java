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
import org.ffp.hbm1201machine.common.machine.behavior.CompressorBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerCompressor}: fluid id, battery, two upgrades; pressure selector buttons. */
public class CompressorMenu extends BaseMenu {

    public static final int FLUID_ID_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int UPGRADE_A = 2;
    public static final int UPGRADE_B = 3;
    public static final int MACHINE_SLOTS = 4;

    public static final int BUTTON_COMPRESSION_0 = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final CompressorBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle powerRequirement;
    private final MenuDataBuilder.Handle compression;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle inputPressure;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle outputFluid;
    private final MenuDataBuilder.Handle outputPressure;

    public CompressorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CompressorMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.COMPRESSOR.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CompressorBehavior compressor ? compressor : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(CompressorBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(
            () -> behavior == null ? 0 : behavior.processTime());
        this.powerRequirement = builder.intValue(
            () -> behavior == null ? 0 : behavior.powerRequirement());
        this.compression = builder.intValue(
            () -> behavior == null ? 0 : behavior.compression());
        this.inputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.inputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.inputTank().getPressure());
        this.outputAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.outputTank().getAmount());
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.outputTank().getFluid()));
        this.outputPressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.outputTank().getPressure());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, FLUID_ID_SLOT, 17, 72));
        addSlot(new SlotItemHandler(machineInventory, BATTERY_SLOT, 152, 72));
        addSlot(new SlotItemHandler(machineInventory, UPGRADE_A, 52, 72));
        addSlot(new SlotItemHandler(machineInventory, UPGRADE_B, 70, 72));
        addPlayerInventory(inventory, 122, 180);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null || id < BUTTON_COMPRESSION_0 || id > 4) return false;
        behavior.setCompression(id);
        return true;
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
        } else if (stack.getItem() instanceof org.ffp.hbm1201machine.common.item.FluidIdentifierItem) {
            moved = moveItemStackTo(stack, FLUID_ID_SLOT, FLUID_ID_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, BATTERY_SLOT, BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, UPGRADE_A, UPGRADE_B + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int progress() { return data.get(progress.index()); }
    public int processTime() { return Math.max(1, data.get(processTime.index())); }
    public int powerRequirement() { return Math.max(1, data.get(powerRequirement.index())); }
    public int compression() { return data.get(compression.index()); }
    public int inputAmount() { return (int) longAt(data, inputAmount.index()); }
    public int outputAmount() { return (int) longAt(data, outputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    @Nullable public Fluid outputFluid() { return FluidIds.byId(data.get(outputFluid.index())); }
    public int inputPressure() { return data.get(inputPressure.index()); }
    public int outputPressure() { return data.get(outputPressure.index()); }
    public int capacity() { return CompressorBehavior.TANK_CAPACITY; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
