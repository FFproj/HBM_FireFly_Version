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
import org.ffp.hbm1201machine.common.machine.behavior.WoodBurnerBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the wood burner: fuel, ash, fluid identifier, container in/out, battery. */
public class WoodBurnerMenu extends BaseMenu {

    public static final int FUEL = WoodBurnerBehavior.FUEL;
    public static final int ASH = WoodBurnerBehavior.ASH_OUT;
    public static final int FLUID_ID = WoodBurnerBehavior.FLUID_ID;
    public static final int CONTAINER_IN = WoodBurnerBehavior.CONTAINER_IN;
    public static final int BATTERY = WoodBurnerBehavior.BATTERY;
    public static final int MACHINE_SLOTS = WoodBurnerBehavior.SLOT_COUNT;
    public static final int BUTTON_TOGGLE = 0;
    public static final int BUTTON_SWITCH = 1;

    private final MachineBlockEntity be;
    @Nullable
    private final WoodBurnerBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle burn;
    private final MenuDataBuilder.Handle maxBurn;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle liquid;
    private final MenuDataBuilder.Handle amount;
    private final MenuDataBuilder.Handle fluid;

    public WoodBurnerMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public WoodBurnerMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.WOOD_BURNER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof WoodBurnerBehavior burner ? burner : null;
        this.machineInventory = behavior != null ? behavior.inventory() : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.burn = builder.intValue(() -> behavior == null ? 0 : behavior.burnTime());
        this.maxBurn = builder.intValue(() -> behavior == null ? 0 : behavior.maxBurnTime());
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.liquid = builder.intValue(() -> behavior != null && behavior.isLiquidBurn() ? 1 : 0);
        this.amount = builder.longValue(() -> behavior == null ? 0L : behavior.tank().getAmount());
        this.fluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, 0, 26, 18));
        addSlot(new SlotItemHandler(machineInventory, 1, 26, 54));
        addSlot(new SlotItemHandler(machineInventory, 2, 98, 54));
        addSlot(new SlotItemHandler(machineInventory, 3, 98, 18));
        addSlot(new SlotItemHandler(machineInventory, 4, 98, 36));
        addSlot(new SlotItemHandler(machineInventory, 5, 143, 54));
        addPlayerInventory(inventory, 104, 162);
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
            moved = moveItemStackTo(stack, FLUID_ID, FLUID_ID + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, CONTAINER_IN, CONTAINER_IN + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, BATTERY, BATTERY + 1, false);
        } else if (WoodBurnerBehavior.isFuel(stack)) {
            moved = moveItemStackTo(stack, FUEL, FUEL + 1, false);
        } else {
            return ItemStack.EMPTY;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_TOGGLE) {
            behavior.toggle();
            be.setChanged();
            return true;
        }
        if (id == BUTTON_SWITCH) {
            behavior.toggleLiquid();
            be.setChanged();
            return true;
        }
        return false;
    }

    public long energy() {
        return longAt(data, energy.index());
    }

    public long maxEnergy() {
        return be.getMaxEnergyStoredLong();
    }

    public int burnTime() {
        return data.get(burn.index());
    }

    public int maxBurnTime() {
        return Math.max(1, data.get(maxBurn.index()));
    }

    public boolean isOn() {
        return data.get(on.index()) != 0;
    }

    public boolean isLiquidBurn() {
        return data.get(liquid.index()) != 0;
    }

    public int amount() {
        return (int) longAt(data, amount.index());
    }

    @Nullable
    public Fluid fluid() {
        return FluidIds.byId(data.get(fluid.index()));
    }

    public int capacity() {
        return WoodBurnerBehavior.TANK_CAPACITY;
    }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
