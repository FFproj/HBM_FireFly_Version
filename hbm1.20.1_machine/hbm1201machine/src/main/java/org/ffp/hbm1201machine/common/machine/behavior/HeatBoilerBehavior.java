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
import net.minecraft.world.level.material.Fluids;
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
import com.fireflytech.core.api.heat.IHeatSource;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.world.MultiblockHelper;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortDirections;
import org.ffp.hbm1201machine.common.item.FluidIdentifierItem;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Heat boiler family, ported from {@code TileEntityHeatBoiler}/{@code ...Industrial}: pulls heat
 * from the block below (10% diffusion) and heats the configured fluid using the legacy
 * {@code FT_Heatable} BOILER steps. WATER -> STEAM is 1:100, OIL -> HOTOIL is 1:1.
 *
 * <p>No GUI: the input type is changed with a fluid identifier (old block behaviour). The output
 * tank keeps the maximum steam-sized capacity for every recipe; old code shrank it for 1:1 oils.
 *
 * <p>Old {@code tryConvert}: when the output tank has no room for even one operation
 * ({@code outputOps == 0}) the boiler clears its shell and detonates a strength-5 explosion at
 * {@code y+2} (old {@code canExplode} config defaults to true). Ported as {@link #explode}.
 */
public final class HeatBoilerBehavior implements MachineBehavior, StatusLineProvider {

    public static final String BOILER = "machine_boiler";
    public static final String INDUSTRIAL_BOILER = "machine_industrial_boiler";

    private record HeatStep(String output, int amountReq, int amountProduced, int heatReq) {
    }

    private static final Map<String, HeatStep> HEATABLE = buildHeatable();

    private final String machine;
    private final int inputCapacity;
    private final int maxHeat;
    private final double diffusion;

    private final HbmFluidTank input;
    private final HbmFluidTank output;
    private final Tanks tanks = new Tanks();
    private final FluidPortConfig portConfig = new FluidPortConfig();

    private int heat;
    private boolean running;
    private boolean dirty;
    /** Old {@code hasExploded}; the block is gone right after the blast, so it is not persisted. */
    private boolean exploded;

    public HeatBoilerBehavior(String machine, int inputCapacity, int maxHeat) {
        this.machine = machine;
        this.inputCapacity = inputCapacity;
        this.maxHeat = maxHeat;
        this.diffusion = 0.1D;
        this.input = new HbmFluidTank(null, inputCapacity, 2, HbmFluidTank.Mode.INPUT);
        this.output = new HbmFluidTank(null, inputCapacity * 100, 2, HbmFluidTank.Mode.OUTPUT);
        // Direct typed calls: devmonitor instrumentation mangles a Fluid local reassignment here.
        // Same trap as the electrolyser: unknown ids return Fluids.EMPTY from the defaulted
        // registry, which would lock the tank to EMPTY and reject every water fill.
        input.setFluid(Fluids.WATER);
        output.setFluid(fluid("steam"));
    }

    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank() { return output; }
    public int heat() { return heat; }
    public int maxHeat() { return maxHeat; }
    public boolean isRunning() { return running; }

    /**
     * Live status for the look-at HUD and the empty-hand right-click report. The boiler has no GUI,
     * so this is the only place a player can see why it is idle (no heat source / empty input).
     */
    public String statusLine() {
        String hint = "";
        if (heat <= 0) {
            hint = "   [正下方需要热源]";
        } else if (input.getAmount() <= 0) {
            hint = "   [输入罐为空]";
        }
        return heat + "/" + maxHeat + " TU"
            + "   -> " + tankLine(input)
            + "   <- " + tankLine(output)
            + hint;
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty" : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity() + " mB";
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§7Heat: §f" + heat + " / " + maxHeat + " TU");
        lines.add("§a→ §f" + tankLine(input));
        lines.add("§c← §f" + tankLine(output));
        if (heat <= 0) {
            lines.add("§cNo heat source below");
        } else if (input.getAmount() <= 0) {
            lines.add("§eInput tank empty");
        }
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        if (running) return MachineStatusLine.of(MachineStatus.WORKING);
        if (heat <= 0) return MachineStatusLine.of(MachineStatus.NO_ENERGY);
        if (input.getAmount() <= 0) return MachineStatusLine.of(MachineStatus.NO_INPUT);
        return MachineStatusLine.of(MachineStatus.IDLE);
    }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        if (exploded) return;
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
        pullHeat(level, be);
        HeatStep step = setupTanks();
        running = step != null && convert(step, be);
        if (running) be.setChanged();
    }

    private void pullHeat(Level level, MachineHost be) {
        BlockPos below = be.getBlockPos().below();
        if (!level.isLoaded(below)) return;
        BlockEntity neighbour = level.getBlockEntity(below);
        if (neighbour instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff > 0) {
                diff = (int) Math.ceil(diff * diffusion);
                diff = Math.min(diff, maxHeat - heat);
                source.useUpHeat(diff);
                heat += diff;
                if (heat > maxHeat) heat = maxHeat;
                return;
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    @Nullable
    private HeatStep setupTanks() {
        Fluid inFluid = input.getFluid();
        if (inFluid == null) return null;
        HeatStep step = HEATABLE.get(pathOf(inFluid));
        if (step == null) return null;
        Fluid outFluid = fluid(step.output());
        if (output.getFluid() != outFluid) {
            if (!output.isEmpty()) return null;
            output.setFluid(fluid(step.output()));
            dirty = true;
        }
        return step;
    }

    private boolean convert(HeatStep step, MachineHost be) {
        int inputOps = input.getAmount() / step.amountReq();
        int outputOps = (output.getCapacity() - output.getAmount()) / step.amountProduced();
        int heatOps = heat / step.heatReq();
        // Old tryConvert explodes on outputOps == 0 even when the other inputs cannot run: a full
        // output tank with a heatable input type is a bomb.
        if (outputOps <= 0) {
            explode(be);
            return false;
        }
        int ops = Math.min(inputOps, Math.min(outputOps, heatOps));
        if (ops <= 0) return false;
        input.setAmount(input.getAmount() - step.amountReq() * ops);
        output.addInternal(step.amountProduced() * ops);
        heat -= step.heatReq() * ops;
        dirty = true;
        return true;
    }

    /**
     * Old {@code outputOps == 0 && canExplode}: clear the shell and the master, then detonate at
     * {@code (x+0.5, y+2, z+0.5)} with strength 5. {@code deformStructure} removes the sliced parts
     * without drops, matching the old {@code setBlockToAir} loop.
     */
    private void explode(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || exploded) return;
        exploded = true;
        running = false;
        BlockPos pos = be.getBlockPos();
        if (be instanceof MachineBlockEntity machine) {
            machine.deformStructure(null);
        }
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5D, pos.getY() + 2.0D, pos.getZ() + 0.5D,
            5.0F, Level.ExplosionInteraction.BLOCK);
    }

    @Override
    public boolean onFluidIdentifier(MachineHost be, ItemStack identifier, Player player) {
        if (!(identifier.getItem() instanceof FluidIdentifierItem item) || !item.hasExplicitFluid(identifier)) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.no_fluid_selected"), true);
            return true;
        }
        Fluid selected = FluidIds.canonical(item.selected(identifier));
        HeatStep step = selected == null ? null : HEATABLE.get(pathOf(selected));
        if (step == null) {
            player.displayClientMessage(Component.translatable("message.hbm1201machine.behavior.not_heatable"), true);
            return true;
        }
        if (input.getFluid() != selected) {
            input.setAmount(0);
            input.setFluid(selected);
            output.setAmount(0);
            Fluid outFluid = fluid(step.output());
            if (outFluid != null) output.setFluid(outFluid);
            dirty = true;
            player.displayClientMessage(Component.translatable("message.hbm1201machine.identifier.set",
                new FluidStack(selected, 1).getDisplayName()), true);
        }
        return true;
    }

    private static Fluid fluid(String path) {
        // Core single-return helper: water/lava resolve to minecraft:, other ids to the resource
        // namespace. Avoids the instrumented generic ForgeRegistry return path.
        return FluidIds.byNameOrWaterWithNamespace(path, "hbm1201resource");
    }

    private static String pathOf(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        return key == null ? "" : key.getPath();
    }

    private static Map<String, HeatStep> buildHeatable() {
        Map<String, HeatStep> map = new HashMap<>();
        // Old FT_Heatable first BOILER step (amountReq, amountProduced, heatReq).
        map.put("air", new HeatStep("airblast", 1, 1, 5));
        map.put("water", new HeatStep("steam", 1, 100, 200));
        map.put("oil", new HeatStep("hotoil", 1, 1, 10));
        map.put("oil_ds", new HeatStep("hotoil_ds", 1, 1, 10));
        map.put("crackoil", new HeatStep("hotcrackoil", 1, 1, 10));
        map.put("crackoil_ds", new HeatStep("hotcrackoil_ds", 1, 1, 10));
        return Map.copyOf(map);
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        return portConfig.view(side, input, output, tanks);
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
        List<Direction> localDirs = MachinePortDirections.of(machine, offset);
        if (localDirs == null || localDirs.isEmpty()) return fluidHandler(side);
        BlockState state = be.getLevel().getBlockState(be.getBlockPos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
            : Direction.NORTH;
        Rotation rotation = MultiblockHelper.rotation(facing);
        List<Direction> worldDirs = new java.util.ArrayList<>(localDirs.size());
        for (Direction local : localDirs) worldDirs.add(rotation.rotate(local));
        return portConfig.viewForPorts(worldDirs, side, input, output, tanks);
    }

    @Override
    public com.fireflytech.core.api.fluid.FluidPortRole fluidPortRole(
            MachineHost be, BlockPos offset, @Nullable Direction side) {
        return portConfig.roleForPorts(MachinePortDirections.worldOf(be, machine, offset), side,
            input, output, tanks);
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return FluidIds.sourceFluids(); }

    /** Tanks behind this machine's fluid ports (分析/215 S3). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, output);
    }

    /** Only this port's side of the machine joins the fluid graph (分析/215 S3). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        input.writeTo(tag, "water");
        output.writeTo(tag, "steam");
        tag.putInt("heat", heat);
        portConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        input.readFrom(tag, "water");
        output.readFrom(tag, "steam");
        // Migrate old/wrong saves where the resource namespace lookup left EMPTY/null.
        if (input.getFluid() == null || input.getFluid() == Fluids.EMPTY) {
            input.setFluid(Fluids.WATER);
        }
        if (output.getFluid() == null || output.getFluid() == Fluids.EMPTY) {
            output.setFluid(fluid("steam"));
        }
        heat = Math.max(0, Math.min(maxHeat, tag.getInt("heat")));
        portConfig.load(tag);
    }

    /** Two-tank external view (input fill, output drain). */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : output.getFluidStack();
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? inputCapacity : output.getCapacity();
        }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && input.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return input.fillInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drainInternal(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drainInternal(maxDrain, action);
        }
        @Override public int getTier() { return 2; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "heat_boiler"; }
    }
}
