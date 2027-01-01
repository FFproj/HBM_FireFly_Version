package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.common.machine.MachineItemInteractions;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import org.ffp.hbm1201machine.common.menu.FurnaceCombinationMenu;
import org.ffp.hbm1201machine.common.recipe.CombinationRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Combination oven, ported from {@code TileEntityFurnaceCombination}:
 * <ul>
 *   <li>four slots: input 0, output 1, empty container 2, filled container 3;</li>
 *   <li>heat pulled from an {@link IHeatSource} below (25% diffusion, 100,000 TU buffer); every
 *       100 TU becomes one progress point and is consumed;</li>
 *   <li>20,000 TU per item (old {@code processTime}); the recipe may also fill the 24,000 mB
 *       output tank (smoke/creosote/etc.);</li>
 *   <li>while running it sets entities above on fire (old AABB x±0.5, y+2..4, z±0.5) and emits
 *       lava particles.</li>
 * </ul>
 */
public final class FurnaceCombinationBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "furnace_combination";

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int CONTAINER_IN = 2;
    public static final int CONTAINER_OUT = 3;
    public static final int SLOT_COUNT = 4;

    public static final int MAX_HEAT = 100_000;
    public static final int PROCESS_TIME = 20_000;
    public static final double DIFFUSION = 0.25D;
    public static final int TANK_CAPACITY = 24_000;
    public static final int TANK_TIER = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == INPUT || slot == CONTAINER_IN;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    /** Old accessible slots 0/1; containers 2/3 are GUI-only. */
    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT)
        .extractAllSides(OUTPUT)
        .build();

    private final HbmFluidTank tank =
        new HbmFluidTank(null, TANK_CAPACITY, TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private int heat;
    private int progress;
    private boolean wasOn;
    private boolean dirty;

    public ItemStackHandler inventory() {
        return inventory;
    }

    public HbmFluidTank tank() {
        return tank;
    }

    public int heat() {
        return heat;
    }

    public int progress() {
        return progress;
    }

    public boolean isRunning() {
        return wasOn;
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }

        pullHeat(level, be);
        unloadContainer();
        wasOn = false;

        ItemStack input = inventory.getStackInSlot(INPUT);
        CombinationRecipe recipe = findRecipe(level, input);
        if (recipe != null && canSmelt(recipe)) {
            int burn = heat / 100;
            if (burn > 0) {
                wasOn = true;
                progress += burn;
                heat -= burn;
                if (progress >= PROCESS_TIME) {
                    progress -= PROCESS_TIME;
                    produce(recipe, input);
                }
                burnEffects(level, be);
                // Old TileEntityFurnaceCombination: SOOT_PER_SECOND * 3 every second.
                if (level.getGameTime() % 20L == 0L) {
                    PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.12F);
                }
            }
        } else {
            progress = 0;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private void pullHeat(Level level, MachineHost be) {
        if (heat >= MAX_HEAT) return;
        BlockPos below = be.getBlockPos().below();
        if (level.isLoaded(below) && level.getBlockEntity(below) instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff > 0) {
                int moved = (int) Math.ceil(diff * DIFFUSION);
                moved = Math.min(moved, MAX_HEAT - heat);
                source.useUpHeat(moved);
                heat += moved;
                return;
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    /** Old {@code tank.unloadTank(2, 3, slots)}: fill a container from the product tank. */
    private void unloadContainer() {
        ItemStack container = inventory.getStackInSlot(CONTAINER_IN);
        if (container.isEmpty()) return;
        ItemStack single = container.copyWithCount(1);
        var preview = MachineItemInteractions.previewDrainTankToContainer(single, tanks, 1_000);
        if (!preview.moved() || preview.container().isEmpty()) return;
        if (!ItemSlotUtil.canInsert(inventory, CONTAINER_OUT, preview.container())) return;
        var moved = MachineItemInteractions.drainTankToContainer(single, tanks, 1_000);
        if (!moved.moved()) return;
        ItemSlotUtil.insert(inventory, CONTAINER_OUT, moved.container());
        container.shrink(1);
        inventory.setStackInSlot(CONTAINER_IN, container.isEmpty() ? ItemStack.EMPTY : container);
        dirty = true;
    }

    @Nullable
    private static CombinationRecipe findRecipe(Level level, ItemStack input) {
        if (input.isEmpty()) return null;
        var container = new net.minecraft.world.SimpleContainer(input);
        return level.getRecipeManager()
            .getRecipeFor(ModRecipeTypes.COMBINATION.get(), container, level)
            .orElse(null);
    }

    private boolean canSmelt(CombinationRecipe recipe) {
        ItemStack out = recipe.output();
        if (out != null && !out.isEmpty()) {
            ItemStack existing = inventory.getStackInSlot(OUTPUT);
            if (!existing.isEmpty()) {
                if (!ItemStack.isSameItemSameTags(existing, out)) return false;
                if (existing.getCount() + out.getCount() > existing.getMaxStackSize()) return false;
            }
        }
        CombinationRecipe.FluidSpec fluid = recipe.fluid();
        if (fluid != null) {
            if (tank.getFluid() != fluid.fluid() && tank.getAmount() > 0) return false;
            if (tank.getFluid() == fluid.fluid()
                && tank.getAmount() + fluid.amount() > tank.getCapacity()) {
                return false;
            }
        }
        return true;
    }

    private void produce(CombinationRecipe recipe, ItemStack input) {
        ItemStack out = recipe.output();
        if (out != null && !out.isEmpty()) {
            ItemSlotUtil.insert(inventory, OUTPUT, out);
        }
        CombinationRecipe.FluidSpec fluid = recipe.fluid();
        if (fluid != null) {
            if (tank.getFluid() != fluid.fluid()) {
                tank.setAmount(0);
                tank.setFluid(fluid.fluid());
            }
            tank.setAmount(tank.getAmount() + fluid.amount());
        }
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    /** Old {@code setFire(5)} on entities in the 1x2x1 volume above the oven + lava particles. */
    private void burnEffects(Level level, MachineHost be) {
        BlockPos pos = be.getBlockPos();
        AABB box = new AABB(pos.getX() - 0.5D, pos.getY() + 2.0D, pos.getZ() - 0.5D,
            pos.getX() + 1.5D, pos.getY() + 4.0D, pos.getZ() + 1.5D);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            entity.setSecondsOnFire(5);
        }
        if (level instanceof ServerLevel server && level.getGameTime() % 15L == 0L) {
            server.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5D, pos.getY() + 2.0D,
                pos.getZ() + 0.5D, 1, 0.4D, 0.1D, 0.4D, 0.0D);
        }
    }

    @Override
    public ItemStackHandler itemHandler() {
        return inventory;
    }

    @Override
    public IItemHandler itemHandler(Direction side) {
        return sided.forSide(side);
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override
    @Nullable
    public Fluid fluidType() {
        return tank.getFluid();
    }

    @Override
    public List<Fluid> fluidTypes() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? List.of() : List.of(fluid);
    }

    /** Old {@code IFluidStandardSenderMK2}: the product tank is output-only. */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return FluidPortRole.OUTPUT;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(FluidPortRole.OUTPUT, List.of(tank), fluidTypes());
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, MachineHost be) {
        return new FurnaceCombinationMenu(windowId, playerInventory, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§6Heat: §f" + heat + " / " + MAX_HEAT + " TU",
            "§7Progress: §f" + progress + " / " + PROCESS_TIME + " TU",
            "§7State: " + (wasOn ? "§aRunning" : "§8Idle"));
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(wasOn ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("prog", progress);
        tag.putInt("heat", heat);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        progress = Math.max(0, Math.min(PROCESS_TIME, tag.getInt("prog")));
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getInt("heat")));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int index) { return tank.getFluidStack(); }
        @Override public int getTankCapacity(int index) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public com.fireflytech.core.api.fluid.FluidPriority getPriority() {
            return com.fireflytech.core.api.fluid.FluidPriority.NORMAL;
        }
        @Override public String name() { return "furnace_combination"; }
    }
}
