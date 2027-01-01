package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.material.CrucibleUtil;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.SidedItemHandler;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.pollution.PollutionSystem;
import com.fireflytech.core.api.pollution.PollutionType;
import com.fireflytech.core.api.fluid.FluidHandlers;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.common.util.ItemSlotUtil;
import org.ffp.hbm1201machine.common.block.MachineBlock;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import org.ffp.hbm1201machine.common.menu.RotaryFurnaceMenu;
import org.ffp.hbm1201machine.common.recipe.RotaryFurnaceRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Rotary furnace, ported from {@code TileEntityMachineRotaryFurnace}.
 *
 * <ul>
 *   <li>slots 0..2 = item inputs, 3 = fluid identifier, 4 = solid fuel (old layout, GUI 176x186);</li>
 *   <li>tank 0 = recipe fluid (16,000 mB), tank 1 = steam (12,000 mB), tank 2 = spent steam
 *       (120 mB); solid fuel plus steam drive the process, no FE;</li>
 *   <li>heat ({@code burnHeat}, default 1.0) is the speed multiplier:
 *       {@code progress += burnHeat / duration} per tick and the steam demand scales with
 *       {@code 1 + 10·log10(burnHeat)};</li>
 *   <li>every 100 mB of consumed steam yields 1 mB of spent steam, exactly like the old
 *       {@code steamUsed} accumulator;</li>
 *   <li>the molten output buffer holds 16 blocks worth of material and pours down in front of
 *       the machine (safe pour, 6 block range, one ingot per tick).</li>
 * </ul>
 */
public final class RotaryFurnaceBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_rotary_furnace";

    public static final int SLOT_COUNT = 5;
    public static final int INPUT_START = 0;
    public static final int INPUT_END = 2;
    public static final int IDENTIFIER_SLOT = 3;
    public static final int FUEL_SLOT = 4;

    public static final int FLUID_CAPACITY = 16_000;
    public static final int STEAM_CAPACITY = 12_000;
    public static final int SPENT_CAPACITY = 120;
    public static final int MAX_OUTPUT = MaterialShape.BLOCK.q(16);
    private static final int STEAM_PER_SPENT = 100;

    /**
     * Port cells (master-local, SOUTH frame), from old {@code getFluidPorts}/{@code getSteamPorts}.
     * Forge 1.7.10 {@code ROTATION_MATRIX[DOWN][SOUTH] = EAST}, so {@code rot = EAST}:
     * fluid inputs sit on the pour (east) side, the steam pair on the west side at the back.
     */
    public static final BlockPos PORT_FLUID_A = new BlockPos(2, 0, 1);
    public static final BlockPos PORT_FLUID_B = new BlockPos(2, 0, -1);
    public static final BlockPos PORT_STEAM_A = new BlockPos(-2, 0, -1);
    public static final BlockPos PORT_STEAM_B = new BlockPos(-1, 0, -1);

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return switch (slot) {
                case INPUT_START, INPUT_START + 1, INPUT_END -> true;
                case IDENTIFIER_SLOT -> stack.getItem() instanceof FluidIdentifierItem;
                case FUEL_SLOT -> ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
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
        .insertAllSides(INPUT_START, FUEL_SLOT)
        .build();

    private final HbmFluidTank fluid = new HbmFluidTank(null, FLUID_CAPACITY, 2,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank steam = new HbmFluidTank(FluidIds.byName("hbm1201resource:steam"),
        STEAM_CAPACITY, 1, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank spentSteam = new HbmFluidTank(
        FluidIds.byName("hbm1201resource:spentsteam"), SPENT_CAPACITY, 0,
        HbmFluidTank.Mode.OUTPUT);

    private float progress;
    private int burnTime;
    private int maxBurnTime;
    private double burnHeat = 1.0D;
    private int steamUsed;
    private boolean running;
    private boolean dirty;
    @Nullable
    private MaterialStack output;

    public ItemStackHandler inventory() { return inventory; }
    public HbmFluidTank fluidTank() { return fluid; }
    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank spentSteamTank() { return spentSteam; }
    public float progress() { return progress; }
    public int burnTime() { return burnTime; }
    public int maxBurnTime() { return maxBurnTime; }
    public boolean isRunning() { return running; }
    @Nullable
    public MaterialStack output() { return output; }

    // ---------------- tick ----------------

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        applyIdentifier();
        running = false;

        RotaryFurnaceRecipe recipe = findRecipe(level);
        if (recipe != null) {
            // Old code only loads fuel while a recipe is matched.
            loadFuel();
            float speed = (float) (1.0D + 10.0D * Math.log10(Math.max(burnHeat, 1.0D)));
            if (canProcess(recipe, speed)) {
                progress += burnHeat / recipe.duration();
                int steamCost = Math.max(1, Math.round(recipe.steam() * speed));
                steam.setAmount(Math.max(0, steam.getAmount() - steamCost));
                steamUsed += steamCost;
                running = true;
                if (burnTime > 0) {
                    burnTime--;
                    PollutionSystem.add(level, be.getBlockPos(), PollutionType.SOOT, 0.004F);
                }
                if (progress >= 1.0F) {
                    progress -= 1.0F;
                    consume(recipe);
                    addOutput(recipe);
                    dirty = true;
                }
            } else {
                progress = 0.0F;
            }
            settleSpentSteam();
        } else {
            progress = 0.0F;
        }

        pour(level, be);
        be.setChanged();
    }

    private void applyIdentifier() {
        ItemStack identifier = inventory.getStackInSlot(IDENTIFIER_SLOT);
        if (identifier.isEmpty() || !fluid.isEmpty()) return;
        if (identifier.getItem() instanceof FluidIdentifierItem item
            && item.hasExplicitFluid(identifier)) {
            Fluid selected = FluidIds.canonical(item.selected(identifier));
            if (selected != null) {
                fluid.setFluid(selected);
                dirty = true;
            }
        }
    }

    private void loadFuel() {
        if (burnTime > 0) return;
        ItemStack fuel = inventory.getStackInSlot(FUEL_SLOT);
        if (fuel.isEmpty()) return;
        int burn = ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
        if (burn <= 0) return;
        double timeMod = isCoke(fuel) ? 1.25D : 1.0D;
        burnHeat = heatOf(fuel);
        burnTime = maxBurnTime = Math.max(1, (int) (burn * timeMod / 2.0D));
        fuel.shrink(1);
        dirty = true;
    }

    private static boolean isCoke(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getPath().startsWith("coke_");
    }

    /** Old {@code ModuleBurnTime} solid/rocket/balefire heat modifiers, simplified to item classes. */
    private static double heatOf(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        String path = id == null ? "" : id.getPath();
        if (path.contains("balefire")) return 10.0D;
        if (path.contains("rocket")) return 3.0D;
        if (path.contains("solid_fuel") || path.contains("solidfuel")) return 1.5D;
        return 1.0D;
    }

    @Nullable
    private RotaryFurnaceRecipe findRecipe(Level level) {
        List<ItemStack> stacks = new ArrayList<>(3);
        for (int slot = INPUT_START; slot <= INPUT_END; slot++) {
            stacks.add(inventory.getStackInSlot(slot));
        }
        for (RotaryFurnaceRecipe recipe
                : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ROTARY_FURNACE.get())) {
            // Old getRecipe(tankType, slots...) matched the fluid too, which keeps input-less
            // fluid recipes (e.g. sodium aluminate -> aluminium) from hijacking item recipes.
            if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
                Fluid required = fluidById(recipe.fluidId());
                if (required == null || fluid.getFluid() != required) continue;
            }
            if (recipe.matchesStacks(stacks)) return recipe;
        }
        return null;
    }

    private boolean canProcess(RotaryFurnaceRecipe recipe, float speed) {
        if (burnTime <= 0) return false;
        if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
            Fluid required = fluidById(recipe.fluidId());
            if (required == null || fluid.getFluid() != required
                || fluid.getAmount() < recipe.fluidAmount()) {
                return false;
            }
        }
        int steamCost = Math.max(1, Math.round(recipe.steam() * speed));
        if (steam.getAmount() < steamCost) return false;
        if (spentSteam.getCapacity() - spentSteam.getAmount() < steamCost / STEAM_PER_SPENT) {
            return false;
        }
        if (steamUsed > 100) return false;
        if (output != null && !output.isEmpty()) {
            if (!output.material().equals(recipe.outputMaterial())) return false;
            if (output.amount() + recipe.outputAmount() > MAX_OUTPUT) return false;
        }
        return true;
    }

    @Nullable
    private static Fluid fluidById(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id)
            : new ResourceLocation("hbm1201resource", id);
        return ForgeRegistries.FLUIDS.getValue(key);
    }

    private void consume(RotaryFurnaceRecipe recipe) {
        for (RotaryFurnaceRecipe.Input input : recipe.inputs()) {
            for (int slot = INPUT_START; slot <= INPUT_END; slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!input.matches(stack)) continue;
                stack.shrink(input.count());
                inventory.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                break;
            }
        }
        if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
            fluid.setAmount(Math.max(0, fluid.getAmount() - recipe.fluidAmount()));
        }
    }

    private void addOutput(RotaryFurnaceRecipe recipe) {
        if (output == null || output.isEmpty()) {
            output = new MaterialStack(recipe.outputMaterial(), recipe.outputAmount());
        } else {
            output.setAmount(Math.min(MAX_OUTPUT, output.amount() + recipe.outputAmount()));
        }
    }

    private void settleSpentSteam() {
        if (steamUsed < STEAM_PER_SPENT) return;
        int produced = steamUsed / STEAM_PER_SPENT;
        int space = spentSteam.getCapacity() - spentSteam.getAmount();
        int moved = Math.min(produced, space);
        steamUsed -= moved * STEAM_PER_SPENT;
        spentSteam.setAmount(spentSteam.getAmount() + moved);
    }

    /** Old output pour: from 2.875 blocks in front of the machine, down 6 blocks, safe. */
    private void pour(Level level, MachineHost be) {
        if (output == null || output.isEmpty()) return;
        BlockState state = level.getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : state.hasProperty(MachineBlock.FACING) ? state.getValue(MachineBlock.FACING)
            : Direction.SOUTH;
        // Old pour point uses `rot = dir.getRotation(DOWN)` (Forge matrix: SOUTH -> EAST), not
        // the facing direction: the stream leaves the side of the kiln.
        Direction rot = facing.getCounterClockWise();
        BlockPos pos = be.getBlockPos();
        Vec3 start = new Vec3(
            pos.getX() + 0.5D + rot.getStepX() * 2.875D,
            pos.getY() + 1.25D,
            pos.getZ() + 0.5D + rot.getStepZ() * 2.875D);
        List<MaterialStack> stacks = List.of(output);
        CrucibleUtil.pourFullStack(level, start, 6.0D, true, stacks,
            MaterialShape.INGOT.quanta());
        if (output.isEmpty()) output = null;
        dirty = true;
    }

    // ---------------- handlers ----------------

    @Override
    public ItemStackHandler itemHandler() { return inventory; }

    @Override
    public IItemHandler itemHandler(Direction side) { return sided.forSide(side); }

    /**
     * Master handler for buckets/automation: steam goes to the steam tank and any other fluid to
     * the recipe tank (the tanks stay separate networks; see {@link #fluidHandlerForPort}). This
     * keeps a steam bucket right-clicked on the machine from filling the untyped recipe tank.
     */
    private final IFluidHandler routed = new IFluidHandler() {
        @Override
        public int getTanks() { return 3; }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> fluid.getFluidStack();
                case 1 -> steam.getFluidStack();
                case 2 -> spentSteam.getFluidStack();
                default -> FluidStack.EMPTY;
            };
        }

        @Override
        public int getTankCapacity(int tank) {
            return switch (tank) {
                case 0 -> fluid.getCapacity();
                case 1 -> steam.getCapacity();
                case 2 -> spentSteam.getCapacity();
                default -> 0;
            };
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            if (stack.isEmpty()) return false;
            return switch (tank) {
                case 0 -> fluid.getFluid() == null || fluid.getFluid() == stack.getFluid();
                case 1 -> steam.getFluid() == stack.getFluid();
                default -> false;
            };
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            if (resource.getFluid() == steam.getFluid()) return steam.fill(resource, action);
            if (resource.getFluid() == spentSteam.getFluid()) return 0;
            return fluid.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return spentSteam.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return spentSteam.drain(maxDrain, action);
        }
    };

    @Override
    public IFluidHandler fluidHandler() {
        return routed;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) { return routed; }

    /**
     * Old tanks are separate networks: the recipe-fluid port must only see tank 0, the steam
     * ports only tanks 1/2. Sharing one three-tank handler let a steam pipe fill the (untyped)
     * recipe tank first, so the steam tank stayed empty and the machine never started.
     */
    @Override
    public IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                             @Nullable Direction side) {
        if (offset.equals(PORT_FLUID_A) || offset.equals(PORT_FLUID_B)) {
            return FluidHandlers.of(List.of(fluid));
        }
        if (offset.equals(PORT_STEAM_A) || offset.equals(PORT_STEAM_B)) {
            return FluidHandlers.of(List.of(steam, spentSteam));
        }
        return fluidHandler();
    }

    @Override
    public List<Fluid> fluidTypes() {
        List<Fluid> types = new ArrayList<>(3);
        if (steam.getFluid() != null) types.add(steam.getFluid());
        if (spentSteam.getFluid() != null) types.add(spentSteam.getFluid());
        if (fluid.getFluid() != null) types.add(fluid.getFluid());
        return types;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        if (offset.equals(PORT_FLUID_A) || offset.equals(PORT_FLUID_B)) {
            Fluid type = fluid.getFluid();
            return type == null ? List.of() : List.of(type);
        }
        if (offset.equals(PORT_STEAM_A) || offset.equals(PORT_STEAM_B)) {
            List<Fluid> types = new ArrayList<>(2);
            if (steam.getFluid() != null) types.add(steam.getFluid());
            if (spentSteam.getFluid() != null) types.add(spentSteam.getFluid());
            return types;
        }
        return fluidTypes();
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        if (offset.equals(PORT_FLUID_A) || offset.equals(PORT_FLUID_B)) {
            return com.fireflytech.core.api.fluid.FluidPortRole.INPUT;
        }
        return com.fireflytech.core.api.fluid.FluidPortRole.BOTH;
    }

    @Override
    public boolean hasMenu() { return true; }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inv, MachineHost be) {
        return new RotaryFurnaceMenu(windowId, inv, (MachineBlockEntity) be);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        return List.of(
            "§7Progress: §f" + Math.round(progress * 100.0F) + "%",
            "§7Fuel: §f" + burnTime + " / " + maxBurnTime,
            "§7Steam: §f" + steam.getAmount() + " / " + STEAM_CAPACITY + " mB",
            "§7Output: §f" + (output == null ? 0 : output.amount()) + " / " + MAX_OUTPUT);
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tag.put("inventory", inventory.serializeNBT());
        fluid.writeTo(tag, "fluid");
        steam.writeTo(tag, "steam");
        spentSteam.writeTo(tag, "spent");
        tag.putFloat("progress", progress);
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putDouble("burnHeat", burnHeat);
        tag.putInt("steamUsed", steamUsed);
        if (output != null && !output.isEmpty()) tag.put("output", output.save());
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        if (tag.contains("inventory")) inventory.deserializeNBT(tag.getCompound("inventory"));
        fluid.readFrom(tag, "fluid");
        steam.readFrom(tag, "steam");
        spentSteam.readFrom(tag, "spent");
        progress = Math.max(0.0F, tag.getFloat("progress"));
        burnTime = tag.getInt("burnTime");
        maxBurnTime = tag.getInt("maxBurnTime");
        burnHeat = tag.contains("burnHeat") ? tag.getDouble("burnHeat") : 1.0D;
        steamUsed = Math.max(0, tag.getInt("steamUsed"));
        output = tag.contains("output") ? MaterialStack.load(tag.getCompound("output")) : null;
    }
}
