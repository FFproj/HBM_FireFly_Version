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
import org.ffp.hbm1201machine.common.machine.behavior.GasTurbineBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineTurbineGas}: battery + fluid identifier, player inventory at 141. */
public class GasTurbineMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = GasTurbineBehavior.SLOT_COUNT;
    public static final int BUTTON_STATE = 0;
    public static final int BUTTON_AUTO = 1;
    /** Button ids 2..62 set the power slider 0..60. */
    public static final int BUTTON_SLIDER_BASE = 2;

    private final MachineBlockEntity be;
    @Nullable private final GasTurbineBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle gasAmount;
    private final MenuDataBuilder.Handle gasFluid;
    private final MenuDataBuilder.Handle lubeAmount;
    private final MenuDataBuilder.Handle waterAmount;
    private final MenuDataBuilder.Handle steamAmount;
    private final MenuDataBuilder.Handle state;
    private final MenuDataBuilder.Handle rpm;
    private final MenuDataBuilder.Handle temp;
    private final MenuDataBuilder.Handle slider;
    private final MenuDataBuilder.Handle auto;
    private final MenuDataBuilder.Handle output;
    private final MenuDataBuilder.Handle throttle;

    public GasTurbineMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GasTurbineMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.TURBINEGAS.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof GasTurbineBehavior turbine ? turbine : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(GasTurbineBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.gasAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.gasTank().getAmount());
        this.gasFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.gasTank().getFluid()));
        this.lubeAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.lubricantTank().getAmount());
        this.waterAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.waterTank().getAmount());
        this.steamAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.hotsteamTank().getAmount());
        this.state = builder.intValue(() -> behavior == null ? 0 : behavior.state());
        this.rpm = builder.intValue(() -> behavior == null ? 0 : behavior.rpm());
        this.temp = builder.intValue(() -> behavior == null ? 0 : behavior.temp());
        this.slider = builder.intValue(() -> behavior == null ? 0 : behavior.slider());
        this.auto = builder.intValue(() -> behavior != null && behavior.autoMode() ? 1 : 0);
        this.output = builder.longValue(
            () -> behavior == null ? 0L : behavior.instantPowerOutput());
        this.throttle = builder.intValue(() -> behavior == null ? 0 : behavior.throttle());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, GasTurbineBehavior.BATTERY_SLOT, 8, 109));
        addSlot(new SlotItemHandler(machineInventory, GasTurbineBehavior.IDENTIFIER_SLOT, 36, 17));
        addPlayerInventory(inventory, 141, 199);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()),
            player, be.getBlockState().getBlock());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        if (id == BUTTON_STATE) {
            behavior.toggleState();
            return true;
        }
        if (id == BUTTON_AUTO) {
            behavior.setAutoMode(!behavior.autoMode());
            return true;
        }
        if (id >= BUTTON_SLIDER_BASE && id <= BUTTON_SLIDER_BASE + GasTurbineBehavior.MAX_SLIDER) {
            behavior.setAutoMode(false);
            behavior.setSlider(id - BUTTON_SLIDER_BASE);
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
        if (index < MENU_MACHINE_SLOTS) {
            moved = moveItemStackTo(stack, MENU_MACHINE_SLOTS, slots.size(), true);
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, GasTurbineBehavior.BATTERY_SLOT,
                GasTurbineBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, GasTurbineBehavior.IDENTIFIER_SLOT,
                GasTurbineBehavior.IDENTIFIER_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int gasAmount() { return data.get(gasAmount.index()); }
    @Nullable public Fluid gasFluid() { return FluidIds.byId(data.get(gasFluid.index())); }
    public int lubeAmount() { return data.get(lubeAmount.index()); }
    public int waterAmount() { return data.get(waterAmount.index()); }
    public int steamAmount() { return data.get(steamAmount.index()); }
    public int state() { return data.get(state.index()); }
    public int rpm() { return data.get(rpm.index()); }
    public int temp() { return data.get(temp.index()); }
    public int slider() { return data.get(slider.index()); }
    public boolean autoMode() { return data.get(auto.index()) != 0; }
    public long output() { return longAt(data, output.index()); }
    public int throttle() { return data.get(throttle.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
