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
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.TurbofanBehavior;
import org.jetbrains.annotations.Nullable;

/** Old {@code ContainerMachineTurbofan}: container in/out, afterburner/upgrade, battery, ID. */
public class TurbofanMenu extends BaseMenu {

    public static final int MENU_MACHINE_SLOTS = TurbofanBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable private final TurbofanBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle output;
    private final MenuDataBuilder.Handle afterburner;

    public TurbofanMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public TurbofanMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.TURBOFAN.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof TurbofanBehavior turbofan ? turbofan : null;
        this.machineInventory = behavior != null
            ? behavior.inventory() : new ItemStackHandler(TurbofanBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.tankAmount = builder.intValue(
            () -> behavior == null ? 0 : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(() -> {
            if (behavior == null || behavior.tank().getFluid() == null) return -1;
            return FluidIds.id(behavior.tank().getFluid());
        });
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.output = builder.longValue(
            () -> behavior == null ? 0L : behavior.lastOutput());
        this.afterburner = builder.intValue(
            () -> behavior == null ? 0 : behavior.afterburnerLevel());
        this.data = builder.build();
        addDataSlots(data);

        addSlot(new net.minecraftforge.items.SlotItemHandler(machineInventory,
            TurbofanBehavior.CONTAINER_IN, 17, 17));
        addSlot(new net.minecraftforge.items.SlotItemHandler(machineInventory,
            TurbofanBehavior.CONTAINER_OUT, 17, 53));
        addSlot(new net.minecraftforge.items.SlotItemHandler(machineInventory,
            TurbofanBehavior.AFTERBURNER_SLOT, 98, 71));
        addSlot(new net.minecraftforge.items.SlotItemHandler(machineInventory,
            TurbofanBehavior.BATTERY_SLOT, 143, 71));
        addSlot(new net.minecraftforge.items.SlotItemHandler(machineInventory,
            TurbofanBehavior.IDENTIFIER_SLOT, 44, 71));
        addPlayerInventory(inventory, 121, 179);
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
            moved = moveItemStackTo(stack, TurbofanBehavior.BATTERY_SLOT,
                TurbofanBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof com.fireflytech.core.api.machine.UpgradeItem upgrade
            && com.fireflytech.core.api.machine.UpgradeType.AFTERBURN
                .matches(upgrade.upgradeType())) {
            moved = moveItemStackTo(stack, TurbofanBehavior.AFTERBURNER_SLOT,
                TurbofanBehavior.AFTERBURNER_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, TurbofanBehavior.IDENTIFIER_SLOT,
                TurbofanBehavior.IDENTIFIER_SLOT + 1, false);
        } else if (stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            moved = moveItemStackTo(stack, TurbofanBehavior.CONTAINER_IN,
                TurbofanBehavior.CONTAINER_IN + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int tankAmount() { return data.get(tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    public long output() { return longAt(data, output.index()); }
    public int afterburner() { return data.get(afterburner.index()); }
}
