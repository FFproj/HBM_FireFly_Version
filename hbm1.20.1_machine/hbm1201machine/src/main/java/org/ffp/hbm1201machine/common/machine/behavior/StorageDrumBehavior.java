package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.item.WasteItem;
import org.ffp.hbm1201machine.common.menu.StorageDrumMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Storage drum, ported from {@code TileEntityStorageDrum}: 24 slots that slowly decay radioactive
 * waste into depleted items plus waste fluid/gas.
 *
 * <p>Old decay chances (default config): long-lived 3 h, short-lived 15 min, tiny variants ten
 * times faster. The drum itself has no energy; the two 16,000 mB tanks are send-only.
 *
 * <p>Not ported: the au-198/pb-209 conversions (the port has billets instead of ingots) and the
 * ambient radiation field the old drum accumulated from its contents.
 */
public final class StorageDrumBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_storage_drum";

    public static final int SLOT_COUNT = 24;
    public static final int TANK_CAPACITY = 16_000;
    public static final int LONG_DECAY_CHANCE = 3 * 60 * 60 * 20;
    public static final int SHORT_DECAY_CHANCE = 15 * 60 * 20;

    /** liquid, gas per waste class (from the old WasteClass enums). */
    private static final int[][] LONG_VALUES = {
        {0, 0}, {0, 50}, {0, 100}, {0, 0}, {0, 250}
    };
    private static final int[][] SHORT_VALUES = {
        {0, 100}, {50, 100}, {150, 500}, {250, 1000}, {350, 1000}, {500, 1000},
        {750, 1000}, {1000, 1000}
    };

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(0, SLOT_COUNT - 1)
        .extractAllSides(0, SLOT_COUNT - 1)
        .build();

    private final HbmFluidTank wasteLiquid = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:wastefluid"), TANK_CAPACITY, 0,
        HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank wasteGas = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:wastegas"), TANK_CAPACITY, 0,
        HbmFluidTank.Mode.OUTPUT);

    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank liquidTank() { return wasteLiquid; }
    public HbmFluidTank gasTank() { return wasteGas; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!(stack.getItem() instanceof WasteItem waste) || waste.depleted()) continue;
            int chance = (waste.family() == WasteItem.Family.LONG
                ? LONG_DECAY_CHANCE : SHORT_DECAY_CHANCE) / (waste.tiny() ? 10 : 1);
            if (level.random.nextInt(Math.max(1, chance)) != 0) continue;
            decayNow(level, slot);
        }
        be.setChanged();
    }

    /** Performs one decay step on {@code slot} regardless of the random chance (used by tests). */
    public boolean decayNow(Level level, int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (!(stack.getItem() instanceof WasteItem waste) || waste.depleted()) return false;
        int wasteClass = waste.wasteClass(stack);
        int[] values = (waste.family() == WasteItem.Family.LONG ? LONG_VALUES : SHORT_VALUES)
            [Math.floorMod(wasteClass, waste.family().classes())];
        int liquid = waste.tiny() ? values[0] / 10 : values[0];
        int gas = waste.tiny() ? values[1] / 10 : values[1];
        if (!canAdd(wasteLiquid, liquid) || !canAdd(wasteGas, gas)) return false;
        add(wasteLiquid, liquid);
        add(wasteGas, gas);
        ItemStack depleted = depleted(waste, stack);
        depleted.setCount(stack.getCount());
        inventory.setStackInSlot(slot, depleted);
        dirty = true;
        return true;
    }

    private static boolean canAdd(HbmFluidTank tank, int amount) {
        return amount <= 0 || tank.getAmount() + amount <= tank.getCapacity();
    }

    private static void add(HbmFluidTank tank, int amount) {
        if (amount <= 0) return;
        tank.setAmount(tank.getAmount() + amount);
    }

    private static ItemStack depleted(WasteItem waste, ItemStack stack) {
        ItemStack out = new ItemStack(switch (waste.family()) {
            case LONG -> waste.tiny()
                ? ModItems.NUCLEAR_WASTE_LONG_DEPLETED_TINY.get()
                : ModItems.NUCLEAR_WASTE_LONG_DEPLETED.get();
            case SHORT -> waste.tiny()
                ? ModItems.NUCLEAR_WASTE_SHORT_DEPLETED_TINY.get()
                : ModItems.NUCLEAR_WASTE_SHORT_DEPLETED.get();
        });
        CompoundTag tag = new CompoundTag();
        tag.putInt("WasteClass", waste.wasteClass(stack));
        out.setTag(tag);
        return out;
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() {
        return FluidHandlers.of(List.of(wasteLiquid, wasteGas));
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) { return fluidHandler(); }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.OUTPUT;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new java.util.ArrayList<>(2);
        if (wasteLiquid.getFluid() != null) types.add(wasteLiquid.getFluid());
        if (wasteGas.getFluid() != null) types.add(wasteGas.getFluid());
        return types;
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new StorageDrumMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Waste fluid: §f" + wasteLiquid.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7Waste gas: §f" + wasteGas.getAmount() + " / " + TANK_CAPACITY + " mB");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        wasteLiquid.writeTo(tag, "liquid");
        wasteGas.writeTo(tag, "gas");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        wasteLiquid.readFrom(tag, "liquid");
        wasteGas.readFrom(tag, "gas");
    }
}
