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
import org.ffp.hbm1201machine.common.machine.behavior.HydrotreaterBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CatalyticReformerBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineHydrotreater}: 11 slots, four tank gauges and an energy bar. */
public class HydrotreaterMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = HydrotreaterBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final HydrotreaterBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle oil;
    private final MenuDataBuilder.Handle hydrogen;
    private final MenuDataBuilder.Handle output1;
    private final MenuDataBuilder.Handle output2;
    private final MenuDataBuilder.Handle oilFluid;
    private final MenuDataBuilder.Handle hydrogenFluid;
    private final MenuDataBuilder.Handle output1Fluid;
    private final MenuDataBuilder.Handle output2Fluid;
    private final MenuDataBuilder.Handle running;

    public HydrotreaterMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public HydrotreaterMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.HYDROTREATER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof HydrotreaterBehavior hydrotreater ? hydrotreater : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.oil = builder.longValue(
            () -> behavior == null ? 0L : behavior.oilTank().getAmount());
        this.hydrogen = builder.longValue(
            () -> behavior == null ? 0L : behavior.hydrogenTank().getAmount());
        this.output1 = builder.longValue(
            () -> behavior == null ? 0L : behavior.output1Tank().getAmount());
        this.output2 = builder.longValue(
            () -> behavior == null ? 0L : behavior.output2Tank().getAmount());
        this.oilFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.oilTank().getFluid()));
        this.hydrogenFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.hydrogenTank().getFluid()));
        this.output1Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.output1Tank().getFluid()));
        this.output2Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.output2Tank().getFluid()));
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.BATTERY_SLOT, 17, 90));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.INPUT_CANISTER_SLOT, 35, 90));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.INPUT_CANISTER_OUT, 35, 108));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.HYDROGEN_CANISTER_SLOT, 53, 90));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.HYDROGEN_CANISTER_OUT, 53, 108));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.OUTPUT1_IN_SLOT, 125, 90));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.OUTPUT1_OUT_SLOT, 125, 108));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.OUTPUT2_IN_SLOT, 143, 90));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.OUTPUT2_OUT_SLOT, 143, 108));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.FLUID_ID_SLOT, 17, 108));
        addSlot(new SlotItemHandler(machineInventory, HydrotreaterBehavior.CATALYST_SLOT, 89, 36));
        addPlayerInventory(inventory, 156);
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
            moved = moveItemStackTo(stack, HydrotreaterBehavior.BATTERY_SLOT,
                HydrotreaterBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, HydrotreaterBehavior.FLUID_ID_SLOT,
                HydrotreaterBehavior.FLUID_ID_SLOT + 1, false);
        } else if (CatalyticReformerBehavior.isCatalyst(stack)) {
            moved = moveItemStackTo(stack, HydrotreaterBehavior.CATALYST_SLOT,
                HydrotreaterBehavior.CATALYST_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, HydrotreaterBehavior.INPUT_CANISTER_SLOT,
                HydrotreaterBehavior.INPUT_CANISTER_SLOT + 1, false)
                || moveItemStackTo(stack, HydrotreaterBehavior.OUTPUT1_IN_SLOT,
                HydrotreaterBehavior.OUTPUT1_IN_SLOT + 1, false)
                || moveItemStackTo(stack, HydrotreaterBehavior.OUTPUT2_IN_SLOT,
                HydrotreaterBehavior.OUTPUT2_IN_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int oilAmount() { return (int) longAt(data, oil.index()); }
    public int hydrogenAmount() { return (int) longAt(data, hydrogen.index()); }
    public int output1Amount() { return (int) longAt(data, output1.index()); }
    public int output2Amount() { return (int) longAt(data, output2.index()); }
    @Nullable public Fluid oilFluid() { return FluidIds.byId(data.get(oilFluid.index())); }
    @Nullable public Fluid hydrogenFluid() { return FluidIds.byId(data.get(hydrogenFluid.index())); }
    @Nullable public Fluid output1Fluid() { return FluidIds.byId(data.get(output1Fluid.index())); }
    @Nullable public Fluid output2Fluid() { return FluidIds.byId(data.get(output2Fluid.index())); }
    public int hydrogenPressure() { return HydrotreaterBehavior.HYDROGEN_PRESSURE; }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

}
