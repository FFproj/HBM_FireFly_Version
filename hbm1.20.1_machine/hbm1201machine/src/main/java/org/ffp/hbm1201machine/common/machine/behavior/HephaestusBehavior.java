package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.fluid.FluidPortRole;
import org.ffp.hbm1201machine.common.machine.PortFluids;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.render.MachineRenderStateSource;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Hephaestus geothermal heat exchanger, ported from {@code TileEntityMachineHephaestus}: 24,000 mB
 * oil in, 24,000 mB hot oil out; 1 mB oil needs 10 heat. Every tick one of ten horizontal 15x15
 * layers below the machine is rescanned; lava gives 5 heat, volcanic lava ore 300 (the port only
 * registers vanilla lava, so those blocks yield 0). The hot-steam/heatable-trait data for other
 * fluids is not ported; this behaviour supports the OIL -> HOTOIL chain only.
 */
public final class HephaestusBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "machine_hephaestus";
    public static final int CAPACITY = 24_000;
    public static final int TANK_TIER = 2;
    public static final int SCAN_RANGE = 7;
    public static final int SCAN_DEPTH = 10;
    public static final int OIL_PER_OP = 1;
    public static final int HEAT_PER_OP = 10;
    public static final int HOT_OIL_PER_OP = 1;
    public static final int LAVA_HEAT = 5;

    private final HbmFluidTank input = new HbmFluidTank(fluid("oil"), CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank output = new HbmFluidTank(fluid("hotoil"), CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    /** Rolling per-layer heat; layer index = gameTime % 10. */
    private final int[] heat = new int[SCAN_DEPTH];
    private int totalHeat;
    private boolean running;
    private boolean dirty;

    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank() { return output; }
    public int totalHeat() { return totalHeat; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        BlockPos pos = be.getBlockPos();

        int layer = (int) (level.getGameTime() % SCAN_DEPTH);
        int y = pos.getY() - 1 - layer;
        int layerHeat = 0;
        if (y >= level.getMinBuildHeight()) {
            for (int dx = -SCAN_RANGE; dx <= SCAN_RANGE; dx++) {
                for (int dz = -SCAN_RANGE; dz <= SCAN_RANGE; dz++) {
                    layerHeat += heatFromBlock(level, pos.offset(dx, -1 - layer, dz));
                }
            }
        }
        heat[layer] = layerHeat;
        totalHeat = 0;
        for (int value : heat) totalHeat += value;

        int inputOps = input.getAmount() / OIL_PER_OP;
        int outputOps = (output.getCapacity() - output.getAmount()) / HOT_OIL_PER_OP;
        int heatOps = totalHeat / HEAT_PER_OP;
        int ops = Math.min(Math.min(inputOps, outputOps), heatOps);
        running = ops > 0;
        if (ops > 0) {
            input.setAmount(input.getAmount() - ops * OIL_PER_OP);
            output.addInternal(ops * HOT_OIL_PER_OP);
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private static int heatFromBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.LAVA)) return LAVA_HEAT;
        // Old volcanic_lava_block / ore_volcano are not registered in the port; a named check
        // keeps future ports working.
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (key != null) {
            if (key.getPath().equals("volcanic_lava_block")) return 150;
            if (key.getPath().equals("ore_volcano")) return 300;
        }
        return 0;
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }
    @Override public List<Fluid> fluidTypes() { return List.of(input.getFluid(), output.getFluid()); }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(input, output);
    }

    /**
     * Explicit port role (分析/215 S4): the old machines expose every tank on every port, so the
     * role follows the tank set — input-only tanks, output-only tanks, or a plain transceiver.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @org.jetbrains.annotations.Nullable Direction side) {
        return PortFluids.roleOf(fluidTanks());
    }

    /** Only the machine's own fluids join each port's graph (分析/215 S4). */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return PortFluids.forPort(fluidPortRole(be, offset, null), fluidTanks(), fluidTypes());
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§6→ §fOil: " + tankLine(input));
        lines.add("§c← §fHot Oil: " + tankLine(output));
        lines.add("§eHeat: §f" + totalHeat + " §7(lava below)");
        lines.add("§7State: " + (running ? "§aHeating" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(running ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    private static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        input.writeTo(tag, "input");
        output.writeTo(tag, "output");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        input.readFrom(tag, "input");
        output.readFrom(tag, "output");
        if (input.getFluid() == null) input.setFluid(fluid("oil"));
        if (output.getFluid() == null) output.setFluid(fluid("hotoil"));
    }

    @Override public boolean renderWorking() { return totalHeat > 0; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return index == 0 ? input.getFluidStack() : output.getFluidStack();
        }
        @Override public int getTankCapacity(int index) { return CAPACITY; }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0 && input.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return input.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drain(resource, action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drain(maxDrain, action);
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "hephaestus"; }
    }
}
