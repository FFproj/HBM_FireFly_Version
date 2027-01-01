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
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.ffp.hbm1201machine.common.recipe.CrackingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Catalytic cracking tower, ported from {@code TileEntityMachineCatalyticCracker}: no power and no
 * GUI. 100 mB input + 200 mB steam yields the recipe's two fluid outputs and 2 mB spent steam,
 * twice per 5-tick cycle. The input type is changed with a fluid identifier.
 */
public final class CatalyticCrackerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_catalytic_cracker";
    public static final int INPUT_CAPACITY = 4_000;
    public static final int STEAM_CAPACITY = 8_000;
    public static final int OUTPUT_CAPACITY = 4_000;
    public static final int SPENT_CAPACITY = 800;
    public static final int CYCLE_INTERVAL = 5;
    public static final int OPERATIONS_PER_CYCLE = 2;
    public static final int SPENT_PER_OPERATION = 2;

    private final HbmFluidTank input = new HbmFluidTank(null, INPUT_CAPACITY, 2, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank steam = new HbmFluidTank(fluid("steam"), STEAM_CAPACITY, 2,
        HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output1 = new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank output2 = new HbmFluidTank(null, OUTPUT_CAPACITY, 2, HbmFluidTank.Mode.OUTPUT);
    private final HbmFluidTank spentSteam = new HbmFluidTank(fluid("spentsteam"), SPENT_CAPACITY, 2,
        HbmFluidTank.Mode.OUTPUT);

    private final Tanks tanks = new Tanks();
    private final Inputs inputs = new Inputs();
    private final Outputs outputs = new Outputs();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    /** Whether the most recent 5-tick cycle completed at least one operation. */
    private boolean running;
    private boolean dirty;

    public CatalyticCrackerBehavior() {
        input.setFluid(fluid("bitumen"));
        steam.setFluid(fluid("steam"));
        spentSteam.setFluid(fluid("spentsteam"));
    }

    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank output1Tank() { return output1; }
    public HbmFluidTank output2Tank() { return output2; }
    public HbmFluidTank spentSteamTank() { return spentSteam; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        if (level.getGameTime() % CYCLE_INTERVAL != 0) return;
        running = false;
        CrackingRecipe recipe = CrackingRecipe.find(level, input.getFluid());
        if (recipe == null) return;
        if (!ensureOutputTypes(recipe)) return;
        for (int i = 0; i < OPERATIONS_PER_CYCLE; i++) {
            if (!crack(recipe)) break;
            running = true;
        }
    }

    private boolean ensureOutputTypes(CrackingRecipe recipe) {
        if (!ensureType(output1, recipe.output1())) return false;
        if (!recipe.output2().isEmpty() && !ensureType(output2, recipe.output2())) return false;
        return true;
    }

    /** Switch an empty tank to the required type; a non-empty mismatched tank stops the machine. */
    private boolean ensureType(HbmFluidTank tank, FluidStack wanted) {
        if (wanted.isEmpty()) return true;
        Fluid fluid = wanted.getFluid();
        if (tank.getFluid() == fluid) return true;
        if (tank.getAmount() > 0) return false;
        tank.setFluid(fluid);
        dirty = true;
        return true;
    }

    private boolean crack(CrackingRecipe recipe) {
        int requiredInput = recipe.inputAmount();
        int requiredSteam = recipe.steamAmount();
        if (input.getAmount() < requiredInput || steam.getAmount() < requiredSteam) return false;
        FluidStack first = recipe.output1();
        FluidStack second = recipe.output2();
        if (first.isEmpty()) return false;
        if (!hasSpace(output1, first.getAmount())) return false;
        if (!second.isEmpty() && !hasSpace(output2, second.getAmount())) return false;
        if (!hasSpace(spentSteam, SPENT_PER_OPERATION)) return false;

        input.setAmount(input.getAmount() - requiredInput);
        steam.setAmount(steam.getAmount() - requiredSteam);
        output1.addInternal(first.getAmount());
        if (!second.isEmpty()) output2.addInternal(second.getAmount());
        spentSteam.addInternal(SPENT_PER_OPERATION);
        dirty = true;
        return true;
    }

    private static boolean hasSpace(HbmFluidTank tank, int amount) {
        return tank.getAmount() + amount <= tank.getCapacity();
    }

    @Override
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!(identifier.getItem() instanceof FluidIdentifierItem item) || !item.hasExplicitFluid(identifier)) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.no_fluid_selected"), true);
            return true;
        }
        Level level = be.getLevel();
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        if (level == null || selected == null || CrackingRecipe.find(level, selected) == null) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.not_crackable"), true);
            return true;
        }
        if (input.getFluid() != selected) {
            input.setAmount(0);
            input.setFluid(selected);
            output1.setAmount(0);
            output2.setAmount(0);
            spentSteam.setAmount(0);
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
        return portConfig.view(side, inputs, outputs, tanks);
    }

    @Override public FluidSideMode fluidSideMode(Direction side) { return portConfig.mode(side); }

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
        return portConfig.viewForPorts(worldDirs, side, inputs, outputs, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, MACHINE, offset), side,
            inputs, outputs, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, steam, output1, output2, spentSteam);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    /** Action-bar line for the look-at HUD (the tower has no GUI). */
    public String statusLine() {
        return "in " + tankLine(input) + " + " + tankLine(steam)
            + " -> " + tankLine(output1) + " | " + tankLine(output2)
            + " | spent " + tankLine(spentSteam);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty" : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(5);
        lines.add("§a→ §fInput: " + tankLine(input));
        lines.add("§a→ §fSteam: " + tankLine(steam));
        lines.add("§c← §fOut 1: " + tankLine(output1));
        lines.add("§c← §fOut 2: " + tankLine(output2));
        lines.add("§7Spent: §f" + tankLine(spentSteam));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (running) return MachineStatusLine.of(MachineStatus.WORKING);
        if (input.isEmpty()) return MachineStatusLine.of(MachineStatus.NO_INPUT);
        if (steam.isEmpty()) return MachineStatusLine.of(MachineStatus.NO_FLUID);
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        input.writeTo(tag, "tank0");
        steam.writeTo(tag, "tank1");
        output1.writeTo(tag, "tank2");
        output2.writeTo(tag, "tank3");
        spentSteam.writeTo(tag, "tank4");
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        input.readFrom(tag, "tank0");
        steam.readFrom(tag, "tank1");
        output1.readFrom(tag, "tank2");
        output2.readFrom(tag, "tank3");
        spentSteam.readFrom(tag, "tank4");
        if (input.getFluid() == null || input.getFluid() == net.minecraft.world.level.material.Fluids.EMPTY) {
            input.setFluid(fluid("bitumen"));
        }
        if (steam.getFluid() == null || steam.getFluid() == net.minecraft.world.level.material.Fluids.EMPTY) {
            steam.setFluid(fluid("steam"));
        }
        if (spentSteam.getFluid() == null || spentSteam.getFluid() == net.minecraft.world.level.material.Fluids.EMPTY) {
            spentSteam.setFluid(fluid("spentsteam"));
        }
        portConfig.load(tag);
    }

    /** Composite view used by unsided queries: inputs fill, outputs drain. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 5; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> input.getFluidStack();
                case 1 -> steam.getFluidStack();
                case 2 -> output1.getFluidStack();
                case 3 -> output2.getFluidStack();
                default -> spentSteam.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) {
            return switch (tank) {
                case 0 -> INPUT_CAPACITY;
                case 1 -> STEAM_CAPACITY;
                case 2, 3 -> OUTPUT_CAPACITY;
                default -> SPENT_CAPACITY;
            };
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank == 0) return input.isFluidValid(0, stack);
            return tank == 1 && steam.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (steam.isFluidValid(0, resource)) return steam.fillInternal(resource, action);
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = output1.drainInternal(resource, action);
            if (!drained.isEmpty()) return drained;
            drained = output2.drainInternal(resource, action);
            return drained.isEmpty() ? spentSteam.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = output1.drainInternal(maxDrain, action);
            if (!drained.isEmpty()) return drained;
            drained = output2.drainInternal(maxDrain, action);
            return drained.isEmpty() ? spentSteam.drainInternal(maxDrain, action) : drained;
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "catalytic_cracker"; }
    }

    /** Input-only view for INPUT faces. */
    private final class Inputs implements IFluidHandler {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : steam.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? INPUT_CAPACITY : STEAM_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (tank == 0) return input.isFluidValid(0, stack);
            return tank == 1 && steam.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (steam.isFluidValid(0, resource)) return steam.fillInternal(resource, action);
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }

    /** Output-only view for OUTPUT faces. */
    private final class Outputs implements IFluidHandler {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return switch (tank) {
                case 0 -> output1.getFluidStack();
                case 1 -> output2.getFluidStack();
                default -> spentSteam.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int tank) { return tank == 2 ? SPENT_CAPACITY : OUTPUT_CAPACITY; }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack drained = output1.drainInternal(resource, action);
            if (!drained.isEmpty()) return drained;
            drained = output2.drainInternal(resource, action);
            return drained.isEmpty() ? spentSteam.drainInternal(resource, action) : drained;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = output1.drainInternal(maxDrain, action);
            if (!drained.isEmpty()) return drained;
            drained = output2.drainInternal(maxDrain, action);
            return drained.isEmpty() ? spentSteam.drainInternal(maxDrain, action) : drained;
        }
    }
}
