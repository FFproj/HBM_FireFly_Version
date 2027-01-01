package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.SilexMenu;
import org.ffp.hbm1201machine.common.recipe.SilexRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * SILEX, ported from {@code TileEntitySILEX}. A FEL has to shine on it every tick; the beam
 * strength (crystal wavelength) gates the recipe and speeds processing up by
 * {@code 2^(beam - recipe + 1) / 2}.
 *
 * <ul>
 *   <li>slots: 0 input, 1 fluid identifier, 2/3 fluid containers (kept for the old layout),
 *       4 main output, 5..10 output queue;</li>
 *   <li>tank: 16,000 mB, default peroxide; inserting an item loads {@code fluid_produced} into
 *       the 16,000 mB internal buffer, each operation drains {@code fluid_consumed};</li>
 *   <li>fluid-fed recipes ({@code fluid_input}) fill the buffer straight from the tank;</li>
 *   <li>outputs are weighted and picked deterministically ({@code recipeIndex += 137}).</li>
 * </ul>
 */
public final class SilexBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_silex";

    public static final int SLOT_COUNT = 11;
    public static final int INPUT = 0;
    public static final int IDENTIFIER_SLOT = 1;
    public static final int CONTAINER_IN = 2;
    public static final int CONTAINER_OUT = 3;
    public static final int OUTPUT = 4;
    public static final int QUEUE_START = 5;
    public static final int QUEUE_END = 10;

    public static final int TANK_CAPACITY = 16_000;
    public static final int BUFFER_CAPACITY = 16_000;
    public static final int PROCESS_TIME = 100;
    private static final int PRIME = 137;
    private static final int FLUID_PER_TICK = 50;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT -> true;
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == IDENTIFIER_SLOT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
        }
    };

    private final SidedItemHandler sided = SidedItemHandler.builder(inventory)
        .insertAllSides(INPUT, IDENTIFIER_SLOT)
        .extractAllSides(OUTPUT, QUEUE_END)
        .build();

    private final HbmFluidTank tank = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:peroxide"), TANK_CAPACITY, 1, HbmFluidTank.Mode.INPUT);

    /** Beam strength for this tick; the FEL sets it and the machine clears it after ticking. */
    private FelCrystalItem.Wavelength mode = FelCrystalItem.Wavelength.NULL;
    private int currentFill;
    private int progress;
    private int recipeIndex;
    private int loadDelay;
    private boolean running;
    private boolean dirty;
    @Nullable
    private ItemStack currentItem;
    @Nullable
    private String currentFluid;

    /**
     * {@link #mode} is the current-tick beam and is cleared at the end of every server tick, so it
     * is useless for the GUI/status (the menu samples after the tick). Keep the last received
     * wavelength for a short window so the player can see that the FEL is hitting the machine.
     */
    private FelCrystalItem.Wavelength lastMode = FelCrystalItem.Wavelength.NULL;
    private int laserTicks = 100;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank tank() { return tank; }
    public int currentFill() { return currentFill; }
    public int progress() { return progress; }
    public FelCrystalItem.Wavelength mode() { return mode; }

    /** Last wavelength received within ~0.5 s; {@code NULL} when the FEL is off/misaligned. */
    public FelCrystalItem.Wavelength displayMode() {
        return laserTicks <= 10 ? lastMode : FelCrystalItem.Wavelength.NULL;
    }

    public boolean isRunning() { return running; }
    @Nullable
    public ItemStack currentItem() { return currentItem == null ? null : currentItem.copy(); }
    @Nullable
    public String currentFluid() { return currentFluid; }

    /** Called by the FEL beam. */
    public void setLaser(FelCrystalItem.Wavelength wavelength) {
        if (wavelength != null && wavelength.ordinal() > mode.ordinal()) mode = wavelength;
    }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        if (mode != FelCrystalItem.Wavelength.NULL) {
            lastMode = mode;
            laserTicks = 0;
        } else {
            laserTicks++;
        }
        applyIdentifier();
        loadFluid(level);
        running = false;
        if (!process(level)) progress = 0;
        dequeue();
        if (currentFill <= 0) {
            currentFill = 0;
            currentItem = null;
            currentFluid = null;
        }
        mode = FelCrystalItem.Wavelength.NULL;
        be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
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

    private void loadFluid(Level level) {
        // Fluid-fed recipes: the tank fluid itself is the input.
        String fluidId = tank.getFluid() == null ? null : fluidId(tank.getFluid());
        if (fluidId != null) {
            SilexRecipe fluidRecipe = fluidRecipe(level, fluidId);
            if (fluidRecipe != null) {
                if (currentFill == 0) {
                    currentFluid = fluidId;
                    currentItem = null;
                }
                if (fluidId.equals(currentFluid)) {
                    int moved = Math.min(FLUID_PER_TICK,
                        Math.min(BUFFER_CAPACITY - currentFill, tank.getAmount()));
                    if (moved > 0) {
                        currentFill += moved;
                        tank.setAmount(tank.getAmount() - moved);
                        dirty = true;
                    }
                }
                return;
            }
        }

        // Old item loading path: peroxide + a matching item, every 20 ticks.
        loadDelay++;
        if (loadDelay > 20) loadDelay = 0;
        if (loadDelay != 0) return;
        if (tank.getFluid() == null
            || tank.getFluid() != FluidIds.byName("hbm1201resource:peroxide")) return;
        ItemStack input = inventory.getStackInSlot(INPUT);
        if (input.isEmpty()) return;
        if (currentItem != null && !ItemStack.isSameItemSameTags(currentItem, input)) return;
        SilexRecipe recipe = itemRecipe(level, input);
        if (recipe == null) return;
        int load = recipe.fluidProduced();
        if (load <= 0 || load > BUFFER_CAPACITY - currentFill || load > tank.getAmount()) return;
        currentFill += load;
        currentItem = input.copy();
        currentItem.setCount(1);
        currentFluid = null;
        tank.setAmount(tank.getAmount() - load);
        input.shrink(1);
        inventory.setStackInSlot(INPUT, input.isEmpty() ? ItemStack.EMPTY : input);
        dirty = true;
    }

    @Nullable
    private SilexRecipe activeRecipe(Level level) {
        if (currentFluid != null) return fluidRecipe(level, currentFluid);
        if (currentItem != null) return itemRecipe(level, currentItem);
        return null;
    }

    @Nullable
    private static SilexRecipe itemRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (SilexRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.SILEX.get())) {
            if (!recipe.fluidInput().isEmpty()) continue;
            if (recipe.matchesStack(stack)) return recipe;
        }
        return null;
    }

    @Nullable
    private static SilexRecipe fluidRecipe(Level level, String fluidId) {
        for (SilexRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.SILEX.get())) {
            if (fluidId.equalsIgnoreCase(recipe.fluidInput())) return recipe;
        }
        return null;
    }

    private boolean process(Level level) {
        SilexRecipe recipe = activeRecipe(level);
        if (recipe == null || currentFill <= 0) return false;
        if (recipe.laser().ordinal() > mode.ordinal()) return false;
        if (currentFill < recipe.fluidConsumed()) return false;
        if (!inventory.getStackInSlot(OUTPUT).isEmpty()) return false;
        int speed = (1 << Math.max(0, mode.ordinal() - recipe.laser().ordinal() + 1)) / 2;
        progress += Math.max(1, speed);
        running = true;
        if (progress >= PROCESS_TIME) {
            currentFill -= recipe.fluidConsumed();
            ItemStack out = recipe.pickOutput(recipeIndex);
            inventory.setStackInSlot(OUTPUT, out);
            progress = 0;
            recipeIndex += PRIME;
            dirty = true;
        }
        return true;
    }

    private void dequeue() {
        ItemStack out = inventory.getStackInSlot(OUTPUT);
        if (out.isEmpty()) return;
        for (int slot = QUEUE_START; slot <= QUEUE_END; slot++) {
            ItemStack queued = inventory.getStackInSlot(slot);
            if (!queued.isEmpty() && ItemStack.isSameItemSameTags(out, queued)
                && queued.getCount() < queued.getMaxStackSize()) {
                queued.grow(1);
                inventory.setStackInSlot(slot, queued);
                out.shrink(1);
                inventory.setStackInSlot(OUTPUT, out.isEmpty() ? ItemStack.EMPTY : out);
                dirty = true;
                return;
            }
        }
        for (int slot = QUEUE_START; slot <= QUEUE_END; slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) {
                inventory.setStackInSlot(slot, out.copy());
                inventory.setStackInSlot(OUTPUT, ItemStack.EMPTY);
                dirty = true;
                return;
            }
        }
    }

    private static String fluidId(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? null : key.getPath();
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    @Override
    public IFluidHandler fluidHandler() { return tank; }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return com.fireflytech.core.api.fluid.FluidPortRole.INPUT;
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new java.util.ArrayList<>(2);
        Fluid peroxide = FluidIds.byName("hbm1201resource:peroxide");
        if (peroxide != null) types.add(peroxide);
        if (tank.getFluid() != null && tank.getFluid() != peroxide) types.add(tank.getFluid());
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
        return new SilexMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        FelCrystalItem.Wavelength shown = displayMode();
        String laser = shown == FelCrystalItem.Wavelength.NULL ? "—" : shown.display();
        return List.of(
            "§7Laser: §f" + laser,
            "§7Buffer: §f" + currentFill + " / " + BUFFER_CAPACITY,
            "§7Progress: §f" + progress + " / " + PROCESS_TIME,
            "§7Tank: §f" + tank.getAmount() + " / " + TANK_CAPACITY + " mB");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        tank.writeTo(tag, "tank");
        tag.putInt("currentFill", currentFill);
        tag.putInt("progress", progress);
        tag.putInt("recipeIndex", recipeIndex);
        tag.putInt("loadDelay", loadDelay);
        tag.putString("mode", mode.name());
        if (currentItem != null) tag.put("currentItem", currentItem.save(new CompoundTag()));
        if (currentFluid != null) tag.putString("currentFluid", currentFluid);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        tank.readFrom(tag, "tank");
        currentFill = Math.max(0, tag.getInt("currentFill"));
        progress = Math.max(0, tag.getInt("progress"));
        recipeIndex = tag.getInt("recipeIndex");
        loadDelay = Math.max(0, tag.getInt("loadDelay"));
        mode = FelCrystalItem.Wavelength.valueOf(
            tag.contains("mode") ? tag.getString("mode") : "NULL");
        currentItem = tag.contains("currentItem")
            ? ItemStack.of(tag.getCompound("currentItem")) : null;
        currentFluid = tag.contains("currentFluid") ? tag.getString("currentFluid") : null;
    }
}
