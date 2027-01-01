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
import org.ffp.hbm1201machine.common.machine.behavior.GasFlareBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineGasFlare}: 6 slots, 176x203 panel, valve/ignition buttons. */
public class GasFlareMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = GasFlareBehavior.SLOT_COUNT;
    public static final int BUTTON_VALVE = 0;
    public static final int BUTTON_IGNITION = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final GasFlareBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle fluid;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle burn;

    public GasFlareMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GasFlareMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.GAS_FLARE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof GasFlareBehavior flare ? flare : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(GasFlareBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.amount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.fluid = builder.intValue(() -> {
            if (behavior == null || behavior.tank().getFluid() == null) return -1;
            return FluidIds.id(behavior.tank().getFluid());
        });
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.burn = builder.intValue(() -> behavior != null && behavior.doesBurn() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, GasFlareBehavior.BATTERY, 143, 71));
        addSlot(new SlotItemHandler(machineInventory, GasFlareBehavior.FLUID_IN, 17, 17));
        addSlot(new OutputSlot(machineInventory, GasFlareBehavior.FLUID_OUT, 17, 53));
        addSlot(new SlotItemHandler(machineInventory, GasFlareBehavior.IDENTIFIER, 35, 71));
        addSlot(new SlotItemHandler(machineInventory, GasFlareBehavior.UPGRADE_0, 80, 71));
        addSlot(new SlotItemHandler(machineInventory, GasFlareBehavior.UPGRADE_1, 98, 71));
        addPlayerInventory(inventory, 121);
    }

    public long power() { return longAt(data, power.index()); }
    public int amount() { return (int) longAt(data, amount.index()); }
    public int capacity() { return behavior == null ? 0 : behavior.tank().getCapacity(); }
    @Nullable public Fluid fluid() { return FluidIds.byId(data.get(fluid.index())); }
    public boolean isOn() { return data.get(on.index()) != 0; }
    public boolean doesBurn() { return data.get(burn.index()) != 0; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_VALVE) {
            behavior.toggleValve();
            return true;
        }
        if (id == BUTTON_IGNITION) {
            behavior.toggleIgnition();
            return true;
        }
        return false;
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
            moved = moveItemStackTo(stack, GasFlareBehavior.IDENTIFIER,
                GasFlareBehavior.IDENTIFIER + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, GasFlareBehavior.BATTERY,
                GasFlareBehavior.BATTERY + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, GasFlareBehavior.UPGRADE_0,
                GasFlareBehavior.UPGRADE_1 + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, GasFlareBehavior.FLUID_IN,
                GasFlareBehavior.FLUID_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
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
