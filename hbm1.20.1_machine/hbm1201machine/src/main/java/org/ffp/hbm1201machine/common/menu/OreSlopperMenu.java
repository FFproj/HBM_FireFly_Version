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
import com.fireflytech.core.common.machine.MachineUpgrades;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.OreSlopperBehavior;
import org.ffp.hbm1201resource.common.init.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerOreSlopper}: 11 machine slots (battery, fluid id, input, six outputs,
 * two upgrades) on the 176x204 {@code gui_ore_slopper.png} panel.
 */
public class OreSlopperMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = OreSlopperBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final OreSlopperBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle waterAmount;
    private final MenuDataBuilder.Handle slopAmount;
    private final MenuDataBuilder.Handle progress;
    private final MenuDataBuilder.Handle duration;
    private final MenuDataBuilder.Handle usage;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle waterFluid;
    private final MenuDataBuilder.Handle slopFluid;

    public OreSlopperMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public OreSlopperMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.ORE_SLOPPER.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof OreSlopperBehavior slopper ? slopper : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.waterAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.waterTank().getAmount());
        this.slopAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.slopTank().getAmount());
        this.progress = builder.longValue(() -> behavior == null ? 0L : behavior.progress());
        this.duration = builder.intValue(() -> behavior == null ? 0 : behavior.duration());
        this.usage = builder.intValue(() -> behavior == null ? 0 : behavior.usage());
        this.running = builder.intValue(
            () -> behavior != null && behavior.isRunning() ? 1 : 0);
        this.waterFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.waterTank().getFluid()));
        this.slopFluid = builder.intValue(
            () -> behavior == null ? -1 : fluidId(behavior.slopTank().getFluid()));
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerOreSlopper coordinates.
        addSlot(new SlotItemHandler(machineInventory, OreSlopperBehavior.BATTERY_SLOT, 8, 72));
        addSlot(new SlotItemHandler(machineInventory, OreSlopperBehavior.FLUID_ID_SLOT, 26, 72));
        addSlot(new SlotItemHandler(machineInventory, OreSlopperBehavior.INPUT_SLOT, 71, 27));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START, 134, 18));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START + 1, 152, 18));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START + 2, 134, 36));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START + 3, 152, 36));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START + 4, 134, 54));
        addSlot(new OutputSlot(machineInventory, OreSlopperBehavior.OUTPUT_START + 5, 152, 54));
        addSlot(new SlotItemHandler(machineInventory, OreSlopperBehavior.UPGRADE_A, 62, 72));
        addSlot(new SlotItemHandler(machineInventory, OreSlopperBehavior.UPGRADE_B, 80, 72));
        addPlayerInventory(inventory, 122);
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
            moved = moveItemStackTo(stack, OreSlopperBehavior.BATTERY_SLOT,
                OreSlopperBehavior.BATTERY_SLOT + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, OreSlopperBehavior.FLUID_ID_SLOT,
                OreSlopperBehavior.FLUID_ID_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, OreSlopperBehavior.UPGRADE_A,
                OreSlopperBehavior.UPGRADE_B + 1, false);
        } else if (stack.is(ModItems.BEDROCK_ORE_BASE.get())) {
            moved = moveItemStackTo(stack, OreSlopperBehavior.INPUT_SLOT,
                OreSlopperBehavior.INPUT_SLOT + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int waterAmount() { return (int) longAt(data, waterAmount.index()); }
    public int slopAmount() { return (int) longAt(data, slopAmount.index()); }
    public int progress() { return (int) longAt(data, progress.index()); }
    public int duration() { return data.get(duration.index()); }
    public int usage() { return data.get(usage.index()); }
    public boolean isRunning() { return data.get(running.index()) != 0; }
    @Nullable public Fluid waterFluid() { return FluidIds.byId(data.get(waterFluid.index())); }
    @Nullable public Fluid slopFluid() { return FluidIds.byId(data.get(slopFluid.index())); }

    private static int fluidId(@Nullable Fluid fluid) {
        return fluid == null ? -1 : FluidIds.id(fluid);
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
