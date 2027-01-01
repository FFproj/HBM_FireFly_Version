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
import org.ffp.hbm1201machine.common.machine.behavior.HeaterOilburnerBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the liquid-fuel heater: fill container, output container, fluid identifier. */
public class HeaterOilburnerMenu extends BaseMenu {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int FLUID_ID_SLOT = 2;
    public static final int MACHINE_SLOTS = 3;
    public static final int BUTTON_TOGGLE = 0;
    public static final int BUTTON_SETTING = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final HeaterOilburnerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle fluid;
    private final MenuDataBuilder.Handle pressure;
    private final MenuDataBuilder.Handle setting;
    private final MenuDataBuilder.Handle on;

    public HeaterOilburnerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public HeaterOilburnerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.HEATER_OILBURNER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof HeaterOilburnerBehavior burner ? burner : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        this.amount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.pressure = builder.intValue(
            () -> behavior == null ? 0 : behavior.tank().getPressure());
        this.setting = builder.intValue(() -> behavior == null ? 0 : behavior.setting());
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);
        addSlot(new SlotItemHandler(machineInventory, INPUT_SLOT, 26, 17));
        addSlot(new SlotItemHandler(machineInventory, OUTPUT_SLOT, 26, 53));
        addSlot(new SlotItemHandler(machineInventory, FLUID_ID_SLOT, 44, 71));
        addPlayerInventory(inventory, 121, 179);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_TOGGLE) {
            behavior.toggle();
            return true;
        }
        if (id == BUTTON_SETTING) {
            behavior.cycleSetting();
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
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, FLUID_ID_SLOT, FLUID_ID_SLOT + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long heat() { return longAt(data, heat.index()); }
    public int amount() { return (int) longAt(data, amount.index()); }
    @Nullable public Fluid fluid() { return FluidIds.byId(data.get(fluid.index())); }
    public int pressure() { return data.get(pressure.index()); }
    public int setting() { return data.get(setting.index()); }
    public boolean isOn() { return data.get(on.index()) != 0; }
    public int capacity() { return HeaterOilburnerBehavior.TANK_CAPACITY; }
    public int maxHeat() { return HeaterOilburnerBehavior.MAX_HEAT; }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
