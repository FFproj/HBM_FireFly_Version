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
import com.fireflytech.core.api.machine.UpgradeItem;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.SolderingStationBehavior;
import org.jetbrains.annotations.Nullable;

/** Menu for the soldering station (old {@code ContainerMachineSolderingStation}, 176x204). */
public class SolderingStationMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = SolderingStationBehavior.SLOT_COUNT;
    public static final int BUTTON_COLLISION = 0;

    private final MachineBlockEntity be;
    @Nullable
    private final SolderingStationBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle power;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle processTime;
    private final MenuDataBuilder.Handle consumption;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle collision;

    public SolderingStationMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SolderingStationMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.SOLDERING_STATION.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof SolderingStationBehavior station ? station : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(SolderingStationBehavior.SLOT_COUNT);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.power = builder.longValue(be::getEnergyStoredLong);
        this.progress = builder.intValue(() -> behavior == null ? 0 : behavior.progress());
        this.processTime = builder.intValue(
            () -> behavior == null ? 0 : Math.max(1, behavior.duration()));
        this.consumption = builder.longValue(
            () -> behavior == null ? 0L : behavior.consumption());
        this.tankAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(() -> {
            Fluid fluid = behavior == null ? null : behavior.tank().getFluid();
            return fluid == null ? -1 : FluidIds.id(fluid);
        });
        this.collision = builder.intValue(
            () -> behavior != null && behavior.collisionPrevention() ? 1 : 0);
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineSolderingStation coordinates.
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new SlotItemHandler(machineInventory, row * 3 + col,
                    17 + col * 18, 18 + row * 18));
            }
        }
        addSlot(new OutputSlot(machineInventory, SolderingStationBehavior.OUTPUT, 107, 27));
        addSlot(new SlotItemHandler(machineInventory, SolderingStationBehavior.BATTERY, 152, 72));
        addSlot(new SlotItemHandler(machineInventory, SolderingStationBehavior.IDENTIFIER, 17, 63));
        addSlot(new SlotItemHandler(machineInventory, SolderingStationBehavior.UPGRADE_A, 89, 63));
        addSlot(new SlotItemHandler(machineInventory, SolderingStationBehavior.UPGRADE_B, 107, 63));
        addPlayerInventory(inventory, 122, 180);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_COLLISION && behavior != null) {
            behavior.toggleCollisionPrevention();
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
        } else if (stack.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            moved = moveItemStackTo(stack, SolderingStationBehavior.BATTERY,
                SolderingStationBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, SolderingStationBehavior.IDENTIFIER,
                SolderingStationBehavior.IDENTIFIER + 1, false);
        } else if (stack.getItem() instanceof UpgradeItem) {
            moved = moveItemStackTo(stack, SolderingStationBehavior.UPGRADE_A,
                SolderingStationBehavior.UPGRADE_B + 1, false);
        } else {
            moved = moveItemStackTo(stack, SolderingStationBehavior.TOPPING_START,
                SolderingStationBehavior.SOLDER + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() {
        return longAt(data, power.index());
    }

    public int progress() {
        return data.get(progress.index());
    }

    public int processTime() {
        return Math.max(1, data.get(processTime.index()));
    }

    public long consumption() {
        return longAt(data, consumption.index());
    }

    public int tankAmount() {
        return (int) longAt(data, tankAmount.index());
    }

    @Nullable
    public Fluid tankFluid() {
        return FluidIds.byId(data.get(tankFluid.index()));
    }

    public boolean collisionPrevention() {
        return data.get(collision.index()) != 0;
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
