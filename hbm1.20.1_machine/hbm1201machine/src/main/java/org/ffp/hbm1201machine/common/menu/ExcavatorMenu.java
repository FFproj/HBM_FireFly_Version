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
import com.fireflytech.core.common.machine.MachineUpgrades;
import com.fireflytech.core.common.menu.BaseMenu;
import com.fireflytech.core.common.menu.MenuDataBuilder;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.machine.behavior.ExcavatorBehavior;
import org.ffp.hbm1201resource.common.item.LegacyDrillbitItem;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ContainerMachineExcavator}: 14 machine slots on the 242x204
 * {@code gui_mining_drill.png} panel. Player rows start at x=41 (not the 176-wide standard x=8).
 */
public class ExcavatorMenu extends BaseMenu {

    public static final int MACHINE_SLOTS = ExcavatorBehavior.SLOT_COUNT;

    private final MachineBlockEntity be;
    @Nullable
    private final ExcavatorBehavior behavior;
    private final IItemHandler machineInventory;
    private final ContainerData data;
    private final MenuDataBuilder.Handle energy;
    private final MenuDataBuilder.Handle tankAmount;
    private final MenuDataBuilder.Handle tankFluid;
    private final MenuDataBuilder.Handle drillFlag;
    private final MenuDataBuilder.Handle crusherFlag;
    private final MenuDataBuilder.Handle wallingFlag;
    private final MenuDataBuilder.Handle veinFlag;
    private final MenuDataBuilder.Handle silkFlag;
    private final MenuDataBuilder.Handle depth;
    private final MenuDataBuilder.Handle running;
    private final MenuDataBuilder.Handle chute;
    private final MenuDataBuilder.Handle drillTier;
    private final MenuDataBuilder.Handle drillSpeed;
    private final MenuDataBuilder.Handle drillVein;
    private final MenuDataBuilder.Handle drillSilk;
    private final MenuDataBuilder.Handle consumption;

    public ExcavatorMenu(int windowId, Inventory inventory, FriendlyByteBuf buf) {
        this(windowId, inventory,
            (MachineBlockEntity) inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public ExcavatorMenu(int windowId, Inventory inventory, MachineBlockEntity be) {
        super(ModMenus.EXCAVATOR.get(), windowId);
        this.be = be;
        this.behavior = be.behavior() instanceof ExcavatorBehavior excavator ? excavator : null;
        this.machineInventory = behavior != null ? behavior.inventory()
            : new ItemStackHandler(MACHINE_SLOTS);
        boolean client = be.getLevel() == null || be.getLevel().isClientSide;
        MenuDataBuilder builder = MenuDataBuilder.of(client);
        this.energy = builder.longValue(be::getEnergyStoredLong);
        this.tankAmount = builder.longValue(
            () -> behavior == null ? 0L : behavior.tank().getAmount());
        this.tankFluid = builder.intValue(() -> {
            if (behavior == null || behavior.tank().getFluid() == null) return -1;
            return FluidIds.id(behavior.tank().getFluid());
        });
        this.drillFlag = builder.intValue(
            () -> behavior != null && behavior.enableDrill() ? 1 : 0);
        this.crusherFlag = builder.intValue(
            () -> behavior != null && behavior.enableCrusher() ? 1 : 0);
        this.wallingFlag = builder.intValue(
            () -> behavior != null && behavior.enableWalling() ? 1 : 0);
        this.veinFlag = builder.intValue(
            () -> behavior != null && behavior.enableVeinMiner() ? 1 : 0);
        this.silkFlag = builder.intValue(
            () -> behavior != null && behavior.enableSilkTouch() ? 1 : 0);
        this.depth = builder.intValue(() -> behavior == null ? 0 : behavior.targetDepth());
        this.running = builder.intValue(
            () -> behavior != null && behavior.operational() ? 1 : 0);
        this.chute = builder.intValue(() -> behavior == null ? 0 : behavior.chuteTimer());
        this.drillTier = builder.intValue(() -> behavior == null ? 0 : behavior.drillTier());
        this.drillSpeed = builder.intValue(
            () -> behavior == null ? 0 : behavior.drillSpeedPercent());
        this.drillVein = builder.intValue(() -> {
            if (behavior == null) return 0;
            LegacyDrillbitItem drill = behavior.installedDrill();
            return drill != null && drill.veinMiner() ? 1 : 0;
        });
        this.drillSilk = builder.intValue(() -> {
            if (behavior == null) return 0;
            LegacyDrillbitItem drill = behavior.installedDrill();
            return drill != null && drill.silkTouch() ? 1 : 0;
        });
        this.consumption = builder.intValue(
            () -> behavior == null ? 0 : behavior.consumption());
        this.data = builder.build();
        addDataSlots(data);

        // Old ContainerMachineExcavator coordinates.
        addSlot(new SlotItemHandler(machineInventory, ExcavatorBehavior.BATTERY, 220, 72));
        addSlot(new SlotItemHandler(machineInventory, ExcavatorBehavior.FLUID_ID, 202, 72));
        addSlot(new SlotItemHandler(machineInventory, ExcavatorBehavior.UPGRADE_A, 136, 75));
        addSlot(new SlotItemHandler(machineInventory, ExcavatorBehavior.UPGRADE_B, 154, 75));
        addSlot(new SlotItemHandler(machineInventory, ExcavatorBehavior.DRILL_SLOT, 172, 75));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new OutputSlot(machineInventory,
                    ExcavatorBehavior.OUTPUT_START + col + row * 3,
                    136 + col * 18, 5 + row * 18));
            }
        }

        // Player inventory starts at x=41 on this 242-wide panel.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 41 + col * 18, 122 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 41 + col * 18, 180));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (behavior == null) return false;
        behavior.toggle(id);
        return true;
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
            moved = moveItemStackTo(stack, ExcavatorBehavior.BATTERY,
                ExcavatorBehavior.BATTERY + 1, false);
        } else if (stack.getItem() instanceof FluidIdentifierItem) {
            moved = moveItemStackTo(stack, ExcavatorBehavior.FLUID_ID,
                ExcavatorBehavior.FLUID_ID + 1, false);
        } else if (stack.getItem() instanceof LegacyDrillbitItem) {
            moved = moveItemStackTo(stack, ExcavatorBehavior.DRILL_SLOT,
                ExcavatorBehavior.DRILL_SLOT + 1, false);
        } else if (MachineUpgrades.isUpgrade(stack)) {
            moved = moveItemStackTo(stack, ExcavatorBehavior.UPGRADE_A,
                ExcavatorBehavior.UPGRADE_B + 1, false);
        } else {
            moved = false;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long energy() { return longAt(data, energy.index()); }
    public int tankAmount() { return (int) longAt(data, tankAmount.index()); }
    @Nullable public Fluid tankFluid() { return FluidIds.byId(data.get(tankFluid.index())); }
    public boolean drill() { return data.get(drillFlag.index()) != 0; }
    public boolean crusher() { return data.get(crusherFlag.index()) != 0; }
    public boolean walling() { return data.get(wallingFlag.index()) != 0; }
    public boolean vein() { return data.get(veinFlag.index()) != 0; }
    public boolean silk() { return data.get(silkFlag.index()) != 0; }
    public int depth() { return data.get(depth.index()); }
    public boolean running() { return data.get(running.index()) != 0; }
    public int chute() { return data.get(chute.index()); }
    public int drillTier() { return data.get(drillTier.index()); }
    public int drillSpeed() { return data.get(drillSpeed.index()); }
    public boolean drillVein() { return data.get(drillVein.index()) != 0; }
    public boolean drillSilk() { return data.get(drillSilk.index()) != 0; }
    public int consumption() { return data.get(consumption.index()); }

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
