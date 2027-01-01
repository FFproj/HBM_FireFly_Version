package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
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
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.item.RtgPelletItem;
import org.ffp.hbm1201machine.common.menu.RadiolysisMenu;
import org.ffp.hbm1201machine.common.recipe.CrackingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Radiolysis chamber, ported from {@code TileEntityMachineRadiolysis}.
 *
 * <ul>
 *   <li>slots 0..9 = RTG pellets, 10/11 = fluid identifier in/out, 12/13 = item in/out
 *       (reserved), 14 = battery (layout kept);</li>
 *   <li>heat = sum of pellet heat; above 100 it cracks fluids every
 *       {@code max(-0.1·(heat−100) + 30, 5)} ticks: 100 mB input → two fluid outputs;</li>
 *   <li>cracking recipes are the refinery's {@code cracking} JSON entries; water has a built-in
 *       recipe (100 mB → 80 peroxide + 20 hydrogen);</li>
 *   <li>the old machine also accumulated {@code heat × 10} FE/t into a purely cosmetic buffer
 *       (no provider interface), kept here as an internal gauge.</li>
 * </ul>
 */
public final class RadiolysisBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_radiolysis";

    public static final int SLOT_COUNT = 15;
    public static final int PELLET_START = 0;
    public static final int PELLET_END = 9;
    public static final int IDENTIFIER_IN = 10;
    public static final int IDENTIFIER_OUT = 11;
    public static final int ITEM_IN = 12;
    public static final int ITEM_OUT = 13;
    public static final int BATTERY = 14;

    public static final int TANK_CAPACITY = 2_000;
    public static final long MAX_POWER = 1_000_000L;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case PELLET_START + 0, PELLET_START + 1, PELLET_START + 2, PELLET_START + 3,
                     PELLET_START + 4, PELLET_START + 5, PELLET_START + 6, PELLET_START + 7,
                     PELLET_START + 8, PELLET_END ->
                    stack.getItem() instanceof RtgPelletItem;
                case IDENTIFIER_IN -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == IDENTIFIER_IN ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 1,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output1 = new HbmFluidTank(null, TANK_CAPACITY, 1,
        HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank output2 = new HbmFluidTank(null, TANK_CAPACITY, 1,
        HbmFluidTank.Mode.OUTPUT);

    private long power;
    private int heat;
    private int crackTimer;
    private boolean running;
    private boolean dirty;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank1() { return output1; }
    public HbmFluidTank outputTank2() { return output2; }
    public long power() { return power; }
    public int heat() { return heat; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        heat = 0;
        for (int slot = PELLET_START; slot <= PELLET_END; slot++) {
            if (inventory.getStackInSlot(slot).getItem() instanceof RtgPelletItem pellet) {
                heat += pellet.heat();
            }
        }
        power = Math.min(MAX_POWER, power + heat * 10L);

        running = false;
        if (heat > 100) {
            // Old code used worldTime % crackTime; an internal timer is equivalent and does not
            // depend on when the server tick lands (also lets selftests tick the behaviour).
            int crackTime = (int) Math.max(-0.1D * (heat - 100) + 30.0D, 5.0D);
            if (++crackTimer >= crackTime) {
                crackTimer = 0;
                running = crack(level);
            }
        } else {
            crackTimer = 0;
        }
        be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_IN);
        if (identifier.isEmpty() || !input.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null) {
                input.setFluid(selected);
                dirty = true;
            }
        }
    }

    /** Outputs for a fluid: built-in water recipe first, then the refinery cracking table. */
    @Nullable
    private Fluids2 outputsFor(Level level, Fluid fluid) {
        if (fluid == Fluids.WATER) {
            Fluid peroxide = FluidIds.byName("hbm1201resource:peroxide");
            Fluid hydrogen = FluidIds.byName("hbm1201resource:hydrogen");
            if (peroxide == null || hydrogen == null) return null;
            return new Fluids2(new FluidStack(peroxide, 80), new FluidStack(hydrogen, 20));
        }
        for (CrackingRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.CRACKING.get())) {
            if (recipe.inputFluid() == fluid) {
                FluidStack first = recipe.output1() == null
                    ? FluidStack.EMPTY : recipe.output1().copy();
                FluidStack second = recipe.output2() == null
                    ? FluidStack.EMPTY : recipe.output2().copy();
                return new Fluids2(first, second);
            }
        }
        return null;
    }

    private record Fluids2(FluidStack first, FluidStack second) {}

    private boolean crack(Level level) {
        if (input.getFluid() == null || input.getAmount() < 100) return false;
        Fluids2 out = outputsFor(level, input.getFluid());
        if (out == null) return false;
        if (!canAccept(output1, out.first()) || !canAccept(output2, out.second())) return false;
        input.setAmount(input.getAmount() - 100);
        fill(output1, out.first());
        fill(output2, out.second());
        dirty = true;
        return true;
    }

    private static boolean canAccept(HbmFluidTank tank, FluidStack stack) {
        if (stack.isEmpty()) return true;
        if (tank.getFluid() != null && tank.getFluid() != stack.getFluid()) return false;
        return tank.getAmount() + stack.getAmount() <= tank.getCapacity();
    }

    private static void fill(HbmFluidTank tank, FluidStack stack) {
        if (stack.isEmpty()) return;
        if (tank.getFluid() == null) tank.setFluid(stack.getFluid());
        tank.setAmount(tank.getAmount() + stack.getAmount());
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return inventory; }

    @Override
    public IFluidHandler fluidHandler() {
        return FluidHandlers.of(List.of(input, output1, output2));
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) { return fluidHandler(); }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.BOTH;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new java.util.ArrayList<>(3);
        if (input.getFluid() != null) types.add(input.getFluid());
        if (output1.getFluid() != null) types.add(output1.getFluid());
        if (output2.getFluid() != null) types.add(output2.getFluid());
        return types;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return fluidTypes();
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new RadiolysisMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Heat: §f" + heat,
            "§7Input: §f" + input.getAmount() + " / " + TANK_CAPACITY + " mB",
            "§7Outputs: §f" + output1.getAmount() + " / " + output2.getAmount() + " mB");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        input.writeTo(tag, "input");
        output1.writeTo(tag, "output1");
        output2.writeTo(tag, "output2");
        tag.putLong("power", power);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        input.readFrom(tag, "input");
        output1.readFrom(tag, "output1");
        output2.readFrom(tag, "output2");
        power = tag.getLong("power");
    }
}
