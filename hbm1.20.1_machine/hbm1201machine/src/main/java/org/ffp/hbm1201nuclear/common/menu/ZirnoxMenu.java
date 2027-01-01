package org.ffp.hbm1201nuclear.common.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201nuclear.common.item.ZirnoxRodItem;
import org.ffp.hbm1201nuclear.common.machine.ZirnoxBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerReactorZirnox}: 24 fuel rods, CO₂/water container slots with take-only
 * returns, and the ON/OFF + vent buttons. The tank/heat/pressure readings are synced through
 * {@link MenuDataBuilder} so the screen draws them without a custom packet.
 */
public class ZirnoxMenu extends BaseMenu {

    public static final int MENU_SLOTS = ZirnoxBehavior.SLOT_COUNT;
    public static final int BUTTON_TOGGLE = 0;
    public static final int BUTTON_VENT = 1;

    /** Old container rod coordinates: 3/4/3/4/3/4/3 lattice. */
    private static final int[] ROD_X = {
        26, 62, 98, 8, 44, 80, 116, 26, 62, 98, 8, 44, 80, 116,
        26, 62, 98, 8, 44, 80, 116, 26, 62, 98,
    };
    private static final int[] ROD_Y = {
        16, 16, 16, 34, 34, 34, 34, 52, 52, 52, 70, 70, 70, 70,
        88, 88, 88, 106, 106, 106, 106, 124, 124, 124,
    };

    private final MachineBlockEntity be;
    @Nullable private final ZirnoxBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle heat;
    private final MenuDataBuilder.Handle pressure;
    private final MenuDataBuilder.Handle carbonDioxide;
    private final MenuDataBuilder.Handle water;
    private final MenuDataBuilder.Handle steam;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle powered;

    public ZirnoxMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ZirnoxMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ZIRNOX.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ZirnoxBehavior zirnox ? zirnox : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(ZirnoxBehavior.SLOT_COUNT);

        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.heat = builder.longValue(() -> behavior == null ? 0L : behavior.heat());
        this.pressure = builder.longValue(() -> behavior == null ? 0L : behavior.pressure());
        this.carbonDioxide = builder.tank(
            () -> behavior == null ? FluidStack.EMPTY : behavior.co2Tank().getFluidStack(),
            () -> behavior == null ? 0L : ZirnoxBehavior.CO2_CAPACITY);
        this.water = builder.tank(
            () -> behavior == null ? FluidStack.EMPTY : behavior.waterTank().getFluidStack(),
            () -> behavior == null ? 0L : ZirnoxBehavior.WATER_CAPACITY);
        this.steam = builder.tank(
            () -> behavior == null ? FluidStack.EMPTY : behavior.steamTank().getFluidStack(),
            () -> behavior == null ? 0L : ZirnoxBehavior.STEAM_CAPACITY);
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.powered = builder.intValue(() -> behavior != null && behavior.redstonePowered() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        for (int i = 0; i < ZirnoxBehavior.ROD_SLOTS; i++) {
            addSlot(new SlotItemHandler(machineInventory, i, ROD_X[i], ROD_Y[i]));
        }
        addSlot(new SlotItemHandler(machineInventory, ZirnoxBehavior.CO2_IN, 143, 124));
        addSlot(new SlotItemHandler(machineInventory, ZirnoxBehavior.WATER_IN, 179, 124));
        addSlot(new OutputSlot(machineInventory, ZirnoxBehavior.CO2_OUT, 143, 142));
        addSlot(new OutputSlot(machineInventory, ZirnoxBehavior.WATER_OUT, 179, 142));

        // Old ContainerReactorZirnox: main inventory at y=174, hotbar at y=232 (203x256 panel).
        addPlayerInventory(inventory, 174);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_TOGGLE) return behavior.toggleFromGui();
        if (id == BUTTON_VENT) {
            behavior.vent(ZirnoxBehavior.VENT_AMOUNT);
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
        if (index < MENU_SLOTS) {
            moved = moveItemStackTo(stack, MENU_SLOTS, slots.size(), true);
        } else if (stack.getItem() instanceof ZirnoxRodItem rod && !rod.depleted()) {
            moved = moveItemStackTo(stack, 0, ZirnoxBehavior.ROD_SLOTS, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            int target = fluidContainerSlot(stack);
            moved = target >= 0 && moveItemStackTo(stack, target, target + 1, false);
        } else {
            moved = false;
        }

        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** CO₂ slot when the container holds CO₂, otherwise the water slot. */
    private int fluidContainerSlot(ItemStack stack) {
        if (behavior == null) return ZirnoxBehavior.CO2_IN;
        int co2Space = ZirnoxBehavior.CO2_CAPACITY - behavior.co2Tank().getAmount();
        if (co2Space > 0 && MachineItemInteractions
            .previewFillTankFromContainer(stack, behavior.co2Tank(), co2Space).moved()) {
            return ZirnoxBehavior.CO2_IN;
        }
        return ZirnoxBehavior.WATER_IN;
    }

    // --- synced values -------------------------------------------------------------------------

    public long heat() { return longAt(data, heat.index()); }
    public long pressure() { return longAt(data, pressure.index()); }

    public int carbonDioxideAmount() { return (int) longAt(data, carbonDioxide.index()); }
    public int carbonDioxideCapacity() { return (int) longAt(data, carbonDioxide.index() + 2); }
    @Nullable public Fluid carbonDioxideFluid() { return FluidIds.byId(data.get(carbonDioxide.index() + 4)); }

    public int waterAmount() { return (int) longAt(data, water.index()); }
    public int waterCapacity() { return (int) longAt(data, water.index() + 2); }
    @Nullable public Fluid waterFluid() { return FluidIds.byId(data.get(water.index() + 4)); }

    public int steamAmount() { return (int) longAt(data, steam.index()); }
    public int steamCapacity() { return (int) longAt(data, steam.index() + 2); }
    @Nullable public Fluid steamFluid() { return FluidIds.byId(data.get(steam.index() + 4)); }

    public boolean isOn() { return data.get(on.index()) != 0; }
    public boolean isRedstonePowered() { return data.get(powered.index()) != 0; }

    /** Slot that never accepts items (old {@code SlotTakeOnly}). */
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
