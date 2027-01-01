package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.AnnihilatorMenu;
import org.ffp.hbm1201machine.common.saveddata.AnnihilatorSavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Annihilator, ported from {@code TileEntityMachineAnnihilator}.
 *
 * <ul>
 *   <li>eleven slots: trash 0, fluid identifier 1, payout outputs 2..7, monitor 8,
 *       payout request 9, payout result 10;</li>
 *   <li>2,500,000 mB input tank; any fluid is accepted and released into the pool;</li>
 *   <li>destroyed items/fluids increment per-pool counters stored in
 *       {@link AnnihilatorSavedData} (per-level, like the old per-world storage);</li>
 *   <li>tags (old ore dictionary) are counted alongside the item id;</li>
 *   <li>no FE.</li>
 * </ul>
 *
 * <p>The old payout milestones live behind {@code GeneralConfig.enable528} and require blueprint
 * items, which this port does not have; the request slot is still consumed and counted, but no
 * payout is produced (matching a default-config old install).
 */
public final class AnnihilatorBehavior implements MachineBehavior, StatusLineProvider, MachineRenderStateSource {

    public static final String MACHINE = "machine_annihilator";

    public static final int TRASH_SLOT = 0;
    public static final int FLUID_ID_SLOT = 1;
    public static final int OUTPUT_START = 2;
    public static final int OUTPUT_END = 7;
    public static final int MONITOR_SLOT = 8;
    public static final int REQUEST_SLOT = 9;
    public static final int PAYOUT_SLOT = 10;
    public static final int SLOT_COUNT = 11;

    public static final int TANK_CAPACITY = 2_500_000;
    public static final String DEFAULT_POOL = "Recycling";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == FLUID_ID_SLOT) return stack.getItem() instanceof FluidIdentifierItem;
            return slot == TRASH_SLOT || slot == MONITOR_SLOT || slot == REQUEST_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FLUID_ID_SLOT || slot == MONITOR_SLOT || slot == PAYOUT_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(TRASH_SLOT, FLUID_ID_SLOT, MONITOR_SLOT, REQUEST_SLOT)
        .extractAllSides(OUTPUT_START, OUTPUT_START + 1, OUTPUT_START + 2,
            OUTPUT_START + 3, OUTPUT_START + 4, OUTPUT_START + 5, PAYOUT_SLOT)
        .build();

    private final HbmFluidTank tank =
        new HbmFluidTank(null, TANK_CAPACITY, 0, HbmFluidTank.Mode.BOTH);
    private final Tanks tanks = new Tanks();

    private String pool = DEFAULT_POOL;
    private long monitor;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public String pool() { return pool; }
    public long monitor() { return monitor; }

    public void setPool(@Nullable String value) {
        if (value == null || value.isEmpty() || value.length() > 20) return;
        pool = value;
        dirty = true;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || !(level instanceof ServerLevel server)) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        AnnihilatorSavedData data = AnnihilatorSavedData.get(server);
        applyIdentifier();

        ItemStack trash = inventory.getStackInSlot(TRASH_SLOT);
        if (!trash.isEmpty()) {
            destroy(data, trash.copy());
            inventory.setStackInSlot(TRASH_SLOT, ItemStack.EMPTY);
            dirty = true;
        }

        if (tank.getAmount() > 0 && tank.getFluid() != null) {
            String key = "fluid:" + FluidIds.nameOf(tank.getFluid());
            data.increment(pool, key, tank.getAmount());
            tank.setAmount(0);
            dirty = true;
        }

        monitor = monitorValue(data);
        processRequest(data);
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(FLUID_ID_SLOT);
        if (identifier.isEmpty() || !tank.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item
                && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null) {
                tank.setFluid(selected);
                dirty = true;
            }
        }
    }

    private void destroy(AnnihilatorSavedData data, ItemStack stack) {
        for (String key : itemKeys(stack)) {
            data.increment(pool, key, stack.getCount());
        }
    }

    private void processRequest(AnnihilatorSavedData data) {
        ItemStack request = inventory.getStackInSlot(REQUEST_SLOT);
        if (request.isEmpty()) return;
        destroy(data, request.copyWithCount(1));
        request.shrink(1);
        inventory.setStackInSlot(REQUEST_SLOT, request.isEmpty() ? ItemStack.EMPTY : request);
        // No 528 blueprint milestones in the port: nothing is paid out.
        dirty = true;
    }

    private long monitorValue(AnnihilatorSavedData data) {
        ItemStack monitorStack = inventory.getStackInSlot(MONITOR_SLOT);
        if (monitorStack.isEmpty()) return 0;
        if (monitorStack.getItem() instanceof FluidIdentifierItem item
                && item.hasExplicitFluid(monitorStack)) {
            Fluid fluid = FluidIds.canonical(item.selected(monitorStack));
            return fluid == null ? 0 : data.get(pool, "fluid:" + FluidIds.nameOf(fluid));
        }
        return data.get(pool, itemKey(monitorStack));
    }

    private static List<String> itemKeys(ItemStack stack) {
        List<String> keys = new ArrayList<>(4);
        keys.add(itemKey(stack));
        stack.getTags().forEach(tag -> keys.add("tag:" + tag.location()));
        return keys;
    }

    private static String itemKey(ItemStack stack) {
        return "item:" + BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    @Override
    public IItemHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    // --- MachineRenderStateSource: the roller/belt spin on the wall clock, always active ---
    @Override public boolean renderWorking() { return true; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new AnnihilatorMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Pool: §f" + pool,
            "§7Monitor: §f" + monitor,
            "§7Tank: §f" + tank.getAmount() + " / " + TANK_CAPACITY + " mB");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putString("pool", pool);
        tag.putLong("monitor", monitor);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        if (tag.contains("pool")) pool = tag.getString("pool");
    }

    /** Fill-only external tank view. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return tank.getFluidStack();
        }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return true;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public String name() { return "annihilator"; }
    }
}
