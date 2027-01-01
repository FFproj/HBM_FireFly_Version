package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideView;
import com.fireflytech.core.api.fluid.HbmFluidStorage;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import org.ffp.hbm1201machine.common.machine.FluidPortConfigurable;
import org.ffp.hbm1201machine.common.machine.FluidPortsConfig;
import com.fireflytech.core.api.machine.StatusLineProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Passive condenser, ported from {@code TileEntityCondenser}: spent steam in, water out, 1:1, no
 * FE and no GUI. Both tanks are 100 mB in the old version. The powered variant subclasses this and
 * overrides the conversion gate and tank sizes.
 *
 * <p>Per-port roles/fluids live in the shared {@link FluidPortsConfig} (分析/215 S1): the tower
 * north/south ports take spent steam, east/west ports give water, and every port can be cycled in
 * world or edited in the generic port overview.
 */
public class CondenserBehavior implements MachineBehavior, StatusLineProvider,
    FluidPortConfigurable {

    public static final String MACHINE = "machine_condenser";
    public static final int TANK_CAPACITY = 100;
    public static final int TANK_TIER = 2;

    protected final HbmFluidTank input;
    protected final HbmFluidTank output;
    private final Tanks tanks = new Tanks();
    private final FluidSideView inputView;
    private final FluidSideView outputView;
    /** Per-port role/fluid overrides; empty means the machine-specific default applies. */
    private final FluidPortsConfig portSettings = new FluidPortsConfig();

    protected int waterTimer;
    protected int throughput;
    protected boolean dirty;

    public CondenserBehavior() {
        this(TANK_CAPACITY, TANK_CAPACITY);
    }

    protected CondenserBehavior(int inputCapacity, int outputCapacity) {
        this.input = new HbmFluidTank(fluid("spentsteam"), inputCapacity, TANK_TIER,
            HbmFluidTank.Mode.INPUT);
        this.output = new HbmFluidTank(Fluids.WATER, outputCapacity, TANK_TIER,
            HbmFluidTank.Mode.OUTPUT);
        this.inputView = new FluidSideView(input, true, false);
        this.outputView = new FluidSideView(output, false, true);
    }

    public HbmFluidTank inputTank() { return input; }
    public HbmFluidTank outputTank() { return output; }
    public int waterTimer() { return waterTimer; }
    public int throughput() { return throughput; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        // Old updateEntity: decrement first, then convert, then reset the timer to 20 while active.
        if (waterTimer > 0) {
            waterTimer--;
            dirty = true;
        }

        int convert = Math.min(input.getAmount(), output.getCapacity() - output.getAmount());
        convert = limitConvert(be, convert);
        throughput = convert;

        if (extraCondition(be, convert)) {
            if (convert > 0) {
                input.setAmount(input.getAmount() - convert);
                output.addInternal(convert);
                waterTimer = 20;
                dirty = true;
            }
            postConvert(be, convert);
        }

        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    /** Powered variant gates conversion on its FE buffer; the passive condenser always converts. */
    protected boolean extraCondition(MachineHost be, int convert) {
        return true;
    }

    /**
     * Powered variant caps the per-tick conversion at what the FE buffer can actually pay for.
     * The old tile converted the whole input in one tick and refused when the buffer could not
     * cover the entire batch, which looked like "FE is present but nothing happens" for a full
     * 1M mB tank. Partial conversion keeps the 10 FE/mB ratio and drains the tank as power arrives.
     */
    protected int limitConvert(MachineHost be, int convert) {
        return convert;
    }

    /** Powered variant consumes {@code convert * 10} FE after a successful conversion. */
    protected void postConvert(MachineHost be, int convert) {
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tanks;
    }

    @Override @Nullable public Fluid fluidType() { return input.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        Fluid in = input.getFluid();
        Fluid out = output.getFluid();
        if (in == null) return out == null ? List.of() : List.of(out);
        if (out == null || out == in) return List.of(in);
        return List.of(in, out);
    }

    // --- per-port roles (分析/213, shared config 分析/215 S1) ------------------------------------

    @Override
    public FluidPortsConfig fluidPorts() {
        return portSettings;
    }

    /**
     * Default split: tower north/south ports take spent steam, east/west ports give water; the
     * powered condenser's corner ports take steam, its side ports give water. The single-block
     * condenser has one port and stays BOTH (old behaviour).
     */
    @Override
    public FluidPortsConfig.Setting defaultFluidPortSetting(MachineHost be, BlockPos offset) {
        String id = be.definition().id();
        boolean split = id.contains("tower") || id.contains("condenser_powered");
        if (!split || (offset.getX() == 0 && offset.getZ() == 0)) {
            return FluidPortsConfig.Setting.BOTH;
        }
        if (id.contains("condenser_powered")) {
            if (offset.getZ() != 0) {
                return new FluidPortsConfig.Setting(FluidPortRole.INPUT, fluid("spentsteam"));
            }
            return new FluidPortsConfig.Setting(FluidPortRole.OUTPUT, Fluids.WATER);
        }
        if (Math.abs(offset.getX()) >= Math.abs(offset.getZ())) {
            return new FluidPortsConfig.Setting(FluidPortRole.OUTPUT, Fluids.WATER);
        }
        return new FluidPortsConfig.Setting(FluidPortRole.INPUT, fluid("spentsteam"));
    }

    /** Cycling INPUT picks the spent-steam tank, OUTPUT the water tank; OFF/BOTH stay untyped. */
    @Override
    @Nullable
    public Fluid fluidForRole(MachineHost be, BlockPos offset, FluidPortRole role) {
        if (role == FluidPortRole.INPUT) return input.getFluid();
        if (role == FluidPortRole.OUTPUT) return output.getFluid();
        return null;
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return configuredFluidTypes(be, offset, fluidTypes());
    }

    @Override
    public List<Fluid> fluidTypesForMaster(MachineHost be) {
        String id = be.definition().id();
        // Multiblock towers/powered condensers expose their ports as separate cells; the master
        // must not register both fluids or the two graphs would meet there again.
        if (id.contains("tower") || id.contains("condenser_powered")) return List.of();
        return fluidTypes();
    }

    @Override
    public @Nullable IFluidHandler fluidHandlerForPort(MachineHost be, BlockPos offset,
                                                       @Nullable Direction side) {
        FluidPortsConfig.Setting setting = fluidPortSetting(be, offset);
        return switch (setting.role()) {
            case INPUT -> inputView;
            case OUTPUT -> outputView;
            case BOTH -> tanks;
            case UNSPECIFIED -> null;
        };
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return fluidPortSetting(be, offset).role();
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        List<String> lines = new ArrayList<>(4);
        lines.add("§a→ §fSpent Steam: " + tankLine(input));
        lines.add("§c← §fWater: " + tankLine(output));
        lines.add("§7Conversion: §f" + throughput + " mB/t");
        lines.add("§7State: " + (waterTimer > 0 ? "§aCondensing" : "§8Idle"));
        return lines;
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(waterTimer > 0
            ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    protected static String tankLine(HbmFluidTank tank) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty" : new FluidStack(fluid, 1).getDisplayName().getString();
        return name + " " + tank.getAmount() + "/" + tank.getCapacity();
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        input.writeTo(tag, "input");
        output.writeTo(tag, "output");
        tag.putInt("waterTimer", waterTimer);
        portSettings.save(tag);
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        input.readFrom(tag, "input");
        output.readFrom(tag, "output");
        // Fixed-type tanks must never come back as another fluid (a corrupt/old save used to be
        // able to turn the water output into a spent-steam provider). Clear the wrong contents.
        Fluid inType = fluid("spentsteam");
        if (!FluidIds.isSame(input.getFluid(), inType)) {
            input.setFluid(inType);
            input.setAmount(0);
        }
        if (!FluidIds.isSame(output.getFluid(), Fluids.WATER)) {
            output.setFluid(Fluids.WATER);
            output.setAmount(0);
        }
        waterTimer = Math.max(0, Math.min(20, tag.getInt("waterTimer")));
        portSettings.load(tag);
    }

    @Nullable
    protected static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    /** Two-tank external view: fill goes to the spent-steam tank, drain comes from the water tank. */
    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 2; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? input.getFluidStack() : output.getFluidStack();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? input.getCapacity() : output.getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 && input.isFluidValid(0, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return input.fill(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return output.drain(maxDrain, action);
        }

        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "condenser"; }
    }
}
