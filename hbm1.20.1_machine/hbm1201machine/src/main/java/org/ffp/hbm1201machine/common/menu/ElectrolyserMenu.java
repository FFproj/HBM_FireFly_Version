package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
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
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.ElectrolyserBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerElectrolyserFluid}: 14 slots, three tank gauges, energy and progress. */
public class ElectrolyserMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ElectrolyserBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ElectrolyserBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle input;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle output1;
    private final MenuDataBuilder.Handle output1Fluid;
    private final MenuDataBuilder.Handle output2;
    private final MenuDataBuilder.Handle output2Fluid;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;

    public ElectrolyserMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ElectrolyserMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ELECTROLYSER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ElectrolyserBehavior electrolyser ? electrolyser : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.input = builder.longValue(
            () -> behavior == null ? 0L : behavior.inputTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.inputTank().getFluid()));
        this.output1 = builder.longValue(
            () -> behavior == null ? 0L : behavior.output1Tank().getAmount());
        this.output1Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.output1Tank().getFluid()));
        this.output2 = builder.longValue(
            () -> behavior == null ? 0L : behavior.output2Tank().getAmount());
        this.output2Fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.output2Tank().getFluid()));
        this.progress = builder.longValue(
            () -> behavior == null ? 0L : behavior.progress());
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.duration());
        this.usage = builder.intValue(() -> behavior == null ? 0 : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.BATTERY_SLOT, 186, 109));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.UPGRADE_A, 186, 140));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.UPGRADE_B, 186, 158));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.FLUID_ID_SLOT, 6, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.ID_SPARE_SLOT, 6, 54));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.INPUT_CANISTER_SLOT, 24, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.INPUT_CANISTER_OUT, 24, 54));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.OUT1_CANISTER_SLOT, 78, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.OUT1_CANISTER_OUT, 78, 54));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.OUT2_CANISTER_SLOT, 134, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.OUT2_CANISTER_OUT, 134, 54));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.BYPRODUCT_SLOT, 154, 18));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.BYPRODUCT_SLOT + 1, 154, 36));
        addSlot(new SlotItemHandler(machineInventory, ElectrolyserBehavior.BYPRODUCT_SLOT + 2, 154, 54));
        addPlayerInventory(inventory, 122);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || behavior == null || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        behavior.setMode(ElectrolyserBehavior.MODE_METAL);
        be.setChanged();
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
            (windowId, inv, p) -> behavior.createMenu(windowId, inv, be),
            be.getBlockState().getBlock().getName()), be.getBlockPos());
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.BATTERY_SLOT,
                ElectrolyserBehavior.BATTERY_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.UPGRADE_A,
                ElectrolyserBehavior.UPGRADE_B + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.FLUID_ID_SLOT,
                ElectrolyserBehavior.FLUID_ID_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, ElectrolyserBehavior.INPUT_CANISTER_SLOT,
                ElectrolyserBehavior.OUT2_CANISTER_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int inputAmount() { return (int) longAt(data, input.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int output1Amount() { return (int) longAt(data, output1.index()); }
    @Nullable public Fluid output1Fluid() { return FluidIds.byId(data.get(output1Fluid.index())); }
    public int output2Amount() { return (int) longAt(data, output2.index()); }
    @Nullable public Fluid output2Fluid() { return FluidIds.byId(data.get(output2Fluid.index())); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public int usage() { return data.get(usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }

}
