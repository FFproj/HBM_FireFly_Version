package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortConfig;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.world.MultiblockHelper;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.recipe.FractionRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fraction tower, ported from {@code TileEntityMachineFractionTower}: 4,000 mB input plus two
 * 4,000 mB outputs, 100 mB every 10 ticks, no power and no GUI. Towers stack every 3 blocks: oil
 * is pushed up and the two fractions are pulled down. Only the bottom segment accepts an
 * identifier change.
 */
public final class FractionTowerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_fraction_tower";
    public static final int TANK_CAPACITY = 4_000;
    public static final int PROCESS_INTERVAL = 10;

    private final HbmFluidTank input = new HbmFluidTank(null, TANK_CAPACITY, 1, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank left = new HbmFluidTank(null, TANK_CAPACITY, 1, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank right = new HbmFluidTank(null, TANK_CAPACITY, 1, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();
    private final Outputs outputs = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private boolean dirty;

    public FractionTowerBehavior() {
        Fluid heavy = fluid("heavyoil");
        Fluid bitumen = fluid("bitumen");
        Fluid smear = fluid("smear");
        if (heavy != null) input.setFluid(heavy);
        if (bitumen != null) left.setFluid(bitumen);
        if (smear != null) right.setFluid(smear);
    }

    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank leftTank() { return left; }
    public HbmFluidTank rightTank() { return right; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        transferStack(level, be);
        if (level.getGameTime() % PROCESS_INTERVAL == 0) {
            FractionRecipe recipe = setupTanks(level);
            if (recipe != null) fractionate(recipe);
        }
    }

    /** Equalize types and move oil up / fractions down inside a 3-block stack. */
    private void transferStack(Level level, MachineHost be) {
        BlockEntity above = level.getBlockEntity(be.getBlockPos().above(3));
        if (!(above instanceof MachineBlockEntity upperBe)
            || !(upperBe.behavior() instanceof FractionTowerBehavior upper)) {
            return;
        }
        equalize(input, upper.input);
        equalize(left, upper.left);
        equalize(right, upper.right);

        int oil = Math.min(input.getAmount(), upper.input.getCapacity() - upper.input.getAmount());
        int toLowerLeft = Math.min(upper.left.getAmount(), left.getCapacity() - left.getAmount());
        int toLowerRight = Math.min(upper.right.getAmount(), right.getCapacity() - right.getAmount());

        if (oil > 0) {
            input.setAmount(input.getAmount() - oil);
            upper.input.setAmount(upper.input.getAmount() + oil);
        }
        if (toLowerLeft > 0) {
            upper.left.setAmount(upper.left.getAmount() - toLowerLeft);
            left.setAmount(left.getAmount() + toLowerLeft);
        }
        if (toLowerRight > 0) {
            upper.right.setAmount(upper.right.getAmount() - toLowerRight);
            right.setAmount(right.getAmount() + toLowerRight);
        }
        if (oil > 0 || toLowerLeft > 0 || toLowerRight > 0) {
            dirty = true;
            upper.dirty = true;
        }
    }

    private static void equalize(HbmFluidTank lower, HbmFluidTank upper) {
        Fluid fluid = lower.getFluid();
        if (upper.getFluid() != fluid) {
            upper.setAmount(0);
            upper.setFluid(fluid);
        }
    }

    @Nullable
    private FractionRecipe setupTanks(Level level) {
        FractionRecipe recipe = FractionRecipe.find(level, input.getFluid());
        if (recipe == null) return null;
        HbmFluidTank[] outputs = {left, right};
        List<FluidStack> products = recipe.outputs();
        for (int i = 0; i < outputs.length; i++) {
            Fluid fluid = FluidIds.canonical(products.get(i).getFluid());
            if (outputs[i].getFluid() != fluid) {
                if (!outputs[i].isEmpty()) return null;
                outputs[i].setFluid(fluid);
                dirty = true;
            }
        }
        return recipe;
    }

    private void fractionate(FractionRecipe recipe) {
        FluidStack first = recipe.outputs().get(0);
        FluidStack second = recipe.outputs().get(1);
        if (input.getAmount() < recipe.inputAmount()) return;
        if (left.getAmount() + first.getAmount() > left.getCapacity()) return;
        if (right.getAmount() + second.getAmount() > right.getCapacity()) return;

        input.setAmount(input.getAmount() - recipe.inputAmount());
        left.addInternal(first.getAmount());
        right.addInternal(second.getAmount());
        dirty = true;
    }

    @Override
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!(identifier.getItem() instanceof FluidIdentifierItem item) || !item.hasExplicitFluid(identifier)) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.no_fluid_selected"), true);
            return true;
        }
        Level level = be.getLevel();
        if (level != null
            && level.getBlockEntity(be.getBlockPos().below(3)) instanceof MachineBlockEntity lowerBe
            && lowerBe.behavior() instanceof FractionTowerBehavior) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.only_bottom"), true);
            return true;
        }
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (selected != null && input.getFluid() != selected) {
            input.setAmount(0);
            input.setFluid(selected);
            dirty = true;
            player.displayClientMessage(Component.translatable("message.hbm1201machine.identifier.set",
                new FluidStack(selected, 1).getDisplayName()), true);
        }
        return true;
    }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, input, outputs, tanks);
    }

    @Override
    public FluidSideMode fluidSideMode(Direction side) {
        return portConfig.mode(side);
    }

    @Override
    public boolean setFluidSideMode(Direction side, FluidSideMode mode) {
        portConfig.set(side, mode);
        dirty = true;
        return true;
    }

    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        List<Direction> localDirs = MachinePortDirections.of(MACHINE, offset);
        if (localDirs == null || localDirs.isEmpty()) return fluidHandler(side);
        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        List<Direction> worldDirs = new java.util.ArrayList<>(localDirs.size());
        for (Direction local : localDirs) worldDirs.add(rotation.rotate(local));
        return portConfig.viewForPorts(worldDirs, side, input, outputs, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            input, outputs, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, left, right);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§a→ §f" + tankLine(input));
        lines.add("§c← §f" + tankLine(left));
        lines.add("§c← §f" + tankLine(right));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        // Passive splitter: fluid is redistributed every tick without a processing state.
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty" : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity() + " mB";
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        input.writeTo(tag, "tank0");
        left.writeTo(tag, "tank1");
        right.writeTo(tag, "tank2");
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        input.readFrom(tag, "tank0");
        left.readFrom(tag, "tank1");
        right.readFrom(tag, "tank2");
        portConfig.load(tag);
    }

    /** Three-tank view: input receives, two outputs send. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> input.getFluidStack();
                case 1 -> left.getFluidStack();
                default -> right.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && input.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = left.drainInternal(resource, action);
            return drained.isEmpty() ? right.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = left.drainInternal(maxDrain, action);
            return drained.isEmpty() ? right.drainInternal(maxDrain, action) : drained;
        }
        @Override public int getTier() { return 1; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "fraction_tower"; }
    }

    /** Output-only view used by OUTPUT faces. */
    private final class Outputs implements IFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? left.getFluidStack() : right.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = left.drainInternal(resource, action);
            return drained.isEmpty() ? right.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = left.drainInternal(maxDrain, action);
            return drained.isEmpty() ? right.drainInternal(maxDrain, action) : drained;
        }
    }
}
