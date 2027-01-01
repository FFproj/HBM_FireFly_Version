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
import org.ffp.hbm1201machine.common.machine.behavior.LargeTurbineBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineLargeTurbine}: two fluid I/O pairs, battery, identifier placeholders. */
public class LargeTurbineMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = LargeTurbineBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable private final LargeTurbineBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle inputAmount;
    private final MenuDataBuilder.Handle inputFluid;
    private final MenuDataBuilder.Handle outputAmount;
    private final MenuDataBuilder.Handle outputFluid;

    public LargeTurbineMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public LargeTurbineMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.LARGE_TURBINE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof LargeTurbineBehavior turbine ? turbine : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(LargeTurbineBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.inputAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.steamTank().getAmount());
        this.inputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.steamTank().getFluid()));
        this.outputAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.spentTank().getAmount());
        this.outputFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.spentTank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 8, 17));
        addSlot(new SlotItemHandler(machineInventory, 1, 8, 53));
        addSlot(new SlotItemHandler(machineInventory, LargeTurbineBehavior.CONTAINER_IN, 44, 17));
        addSlot(new SlotItemHandler(machineInventory, LargeTurbineBehavior.CONTAINER_OUT, 44, 53));
        addSlot(new SlotItemHandler(machineInventory, LargeTurbineBehavior.BATTERY_SLOT, 98, 53));
        addSlot(new SlotItemHandler(machineInventory, 5, 152, 17));
        addSlot(new SlotItemHandler(machineInventory, 6, 152, 53));
        addPlayerInventory(inventory, 84);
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
        if (index < MENU_MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, LargeTurbineBehavior.BATTERY_SLOT,
                LargeTurbineBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, LargeTurbineBehavior.CONTAINER_IN,
                LargeTurbineBehavior.CONTAINER_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int inputAmount() { return data.get(inputAmount.index()); }
    @Nullable public Fluid inputFluid() { return FluidIds.byId(data.get(inputFluid.index())); }
    public int outputAmount() { return data.get(outputAmount.index()); }
    @Nullable public Fluid outputFluid() { return FluidIds.byId(data.get(outputFluid.index())); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
