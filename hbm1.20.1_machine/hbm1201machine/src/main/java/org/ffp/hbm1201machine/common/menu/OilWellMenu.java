package org.ffp.hbm1201machine.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.machine.behavior.FrackingTowerBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.OilDrillBehavior;
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.jetbrains.annotations.Nullable;

/**
 * Oil-well GUI shared by well/pumpjack/fracking (old {@code ContainerMachineOilWell}):
 * battery, oil container in/out, gas container in/out, two upgrade slots; 184x190 panel.
 */
public class OilWellMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = OilDrillBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final OilDrillBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle oil;
    private final MenuDataBuilder.Handle gas;
    private final MenuDataBuilder.Handle indicator;
    private final MenuDataBuilder.Handle fracksol;

    public OilWellMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public OilWellMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.OIL_WELL.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof OilDrillBehavior drill ? drill : null;
        this.machineInventory = behavior != null
            ? behavior.itemHandler() : new ItemStackHandler(OilDrillBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.oil = builder.longValue(
            () -> behavior == null ? 0L : behavior.oilTank().getAmount());
        this.gas = builder.longValue(
            () -> behavior == null ? 0L : behavior.gasTank().getAmount());
        this.indicator = builder.intValue(() -> behavior == null ? 0 : behavior.indicator());
        this.fracksol = builder.longValue(this::fracksolTankAmount);
        this.data = builder.build();
        addDataSlots(data);

        // Coordinates from the 1.7.10 jar's ContainerMachineOilWell (8 slots, 176x166 GUI).
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.BATTERY, 8, 53));
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.OIL_IN, 80, 17));
        addSlot(new OutputSlot(machineInventory, OilDrillBehavior.OIL_OUT, 80, 53));
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.GAS_IN, 125, 17));
        addSlot(new OutputSlot(machineInventory, OilDrillBehavior.GAS_OUT, 125, 53));
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.UPGRADE_0, 152, 17));
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.UPGRADE_1, 152, 35));
        addSlot(new SlotItemHandler(machineInventory, OilDrillBehavior.UPGRADE_2, 152, 53));
        addPlayerInventory(inventory, 84);
    }

    public long energy() { return longAt(data, energy.index()); }
    public long energyCapacity() { return be.getMaxEnergyStoredLong(); }
    public int oilAmount() { return (int) longAt(data, oil.index()); }
    public int gasAmount() { return (int) longAt(data, gas.index()); }
    public int oilCapacity() { return behavior == null ? OilDrillBehavior.TANK_CAPACITY : behavior.oilTank().getCapacity(); }
    public int gasCapacity() { return behavior == null ? OilDrillBehavior.TANK_CAPACITY : behavior.gasTank().getCapacity(); }
    public int indicator() { return data.get(indicator.index()); }
    public int tankCount() { return behavior == null ? 2 : behavior.tankCount(); }
    public int fracksolAmount() { return (int) longAt(data, fracksol.index()); }
    public int fracksolCapacity() {
        return behavior instanceof org.ffp.hbm1201machine.common.machine.behavior.FrackingTowerBehavior fracking
            ? fracking.fracksolTank().getCapacity() : 0;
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
            moved = moveItemStackTo(stack, OilDrillBehavior.BATTERY,
                OilDrillBehavior.BATTERY + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, OilDrillBehavior.UPGRADE_0,
                OilDrillBehavior.UPGRADE_2 + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, OilDrillBehavior.OIL_IN,
                OilDrillBehavior.OIL_IN + 1, false)
                || moveItemStackTo(stack, OilDrillBehavior.GAS_IN,
                OilDrillBehavior.GAS_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Old {@code SlotTakeOnly}: container outputs cannot be inserted by hand. */
    private static final class OutputSlot extends SlotItemHandler {
        private OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    private long fracksolTankAmount() {
        return behavior instanceof FrackingTowerBehavior fracking
            ? fracking.fracksolTank().getAmount() : 0L;
    }
}
