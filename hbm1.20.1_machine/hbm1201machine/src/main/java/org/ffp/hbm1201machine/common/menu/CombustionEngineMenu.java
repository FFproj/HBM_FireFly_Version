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
import org.ffp.hbm1201machine.common.machine.behavior.CombustionEngineBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerCombustionEngine}: container in/out, piston set, battery, identifier. */
public class CombustionEngineMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = CombustionEngineBehavior.SLOT_COUNT;
    public static final int BUTTON_TOGGLE = 0;
    /** Button ids 1..31 set throttle 0..30. */
    public static final int BUTTON_SETTING_BASE = 1;

    private final MachineBlockEntity be;
    @Nullable private final CombustionEngineBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle setting;
    private final MenuDataBuilder.Handle on;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle heat;

    public CombustionEngineMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public CombustionEngineMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.COMBUSTION_ENGINE.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof CombustionEngineBehavior engine ? engine : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(CombustionEngineBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.tankAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.tank().getFluid()));
        this.setting = builder.intValue(
            () -> behavior == null ? 0 : behavior.setting());
        this.on = builder.intValue(() -> behavior != null && behavior.isOn() ? 1 : 0);
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.heat = builder.longValue(
            () -> behavior == null ? 0L : behavior.heatPerMb());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new SlotItemHandler(machineInventory, CombustionEngineBehavior.CONTAINER_IN, 17, 17));
        addSlot(new SlotItemHandler(machineInventory, CombustionEngineBehavior.CONTAINER_OUT, 17, 53));
        addSlot(new SlotItemHandler(machineInventory, CombustionEngineBehavior.PISTON_SLOT, 88, 71));
        addSlot(new SlotItemHandler(machineInventory, CombustionEngineBehavior.BATTERY_SLOT, 143, 71));
        addSlot(new SlotItemHandler(machineInventory, CombustionEngineBehavior.IDENTIFIER_SLOT, 35, 71));
        addPlayerInventory(inventory, 121);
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
        if (id >= BUTTON_SETTING_BASE && id <= BUTTON_SETTING_BASE + CombustionEngineBehavior.MAX_SETTING) {
            behavior.setSetting(id - BUTTON_SETTING_BASE);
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
            moved = moveItemStackTo(stack, CombustionEngineBehavior.BATTERY_SLOT,
                CombustionEngineBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, CombustionEngineBehavior.IDENTIFIER_SLOT,
                CombustionEngineBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (isPistonSet(stack)) {
            moved = moveItemStackTo(stack, CombustionEngineBehavior.PISTON_SLOT,
                CombustionEngineBehavior.PISTON_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, CombustionEngineBehavior.CONTAINER_IN,
                CombustionEngineBehavior.CONTAINER_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private static boolean isPistonSet(ItemStack stack) {
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getPath().startsWith("piston_set_");
    }

    public long energy() { return longAt(data, energy.index()); }
    public int tankAmount() { return data.get(tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public int setting() { return data.get(setting.index()); }
    public boolean isOn() { return data.get(on.index()) != 0; }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public long heatPerMb() { return longAt(data, heat.index()); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
    }
}
