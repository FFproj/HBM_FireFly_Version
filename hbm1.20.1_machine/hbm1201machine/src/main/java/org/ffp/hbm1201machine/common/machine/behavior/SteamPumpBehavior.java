package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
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
import java.util.Set;

/**
 * Steam water pump, ported from {@code TileEntityMachinePumpSteam} / {@code TileEntityMachinePumpBase}:
 * 1,000 mB steam, 10 mB spent steam, 100,000 mB water. Each tick 100 mB steam becomes 1 mB spent
 * steam + 1,000 mB water, but only below y=70 and with a soil bed underneath (old
 * {@code checkGround}: 3x3 bottom layer solid, >=50% valid soil across 3x3x4).
 */
public final class SteamPumpBehavior implements MachineBehavior, MachineRenderStateSource,
    StatusLineProvider {

    public static final String MACHINE = "pump_steam";
    public static final int STEAM_CAPACITY = 1_000;
    public static final int SPENT_CAPACITY = 10;
    public static final int WATER_CAPACITY = 100_000;
    public static final int TANK_TIER = 2;
    public static final int STEAM_PER_OP = 100;
    public static final int SPENT_PER_OP = 1;
    public static final int WATER_PER_OP = 1_000;
    public static final int GROUND_HEIGHT = 70;
    public static final int GROUND_DEPTH = 4;

    /** Old {@code validBlocks}: grass/dirt/sand/mycelium + HBM waste soils. */
    private static final Set<String> VALID_SOILS = Set.of(
        "minecraft:grass_block", "minecraft:dirt", "minecraft:sand", "minecraft:mycelium",
        "hbm1201resource:waste_earth", "hbm1201resource:dirt_dead",
        "hbm1201resource:dirt_oily", "hbm1201resource:sand_dirty",
        "hbm1201resource:sand_dirty_red", "hbm1201machine:waste_earth",
        "hbm1201machine:dirt_dead", "hbm1201machine:dirt_oily",
        "hbm1201machine:sand_dirty", "hbm1201machine:sand_dirty_red");

    private final HbmFluidTank steam = new HbmFluidTank(fluid("steam"), STEAM_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.INPUT);
    private final HbmFluidTank spent = new HbmFluidTank(fluid("spentsteam"), SPENT_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    /** Water is vanilla's fluid: ModFluids deliberately skips its own "water" entry. */
    private final HbmFluidTank water = new HbmFluidTank(Fluids.WATER, WATER_CAPACITY,
        TANK_TIER, HbmFluidTank.Mode.OUTPUT);
    private final Tanks tanks = new Tanks();

    private boolean onGround;
    private boolean running;
    private boolean dirty;
    private int groundCheckTimer;
    private int lastWaterPerTick;

    public HbmFluidTank steamTank() { return steam; }
    public HbmFluidTank spentTank() { return spent; }
    public HbmFluidTank waterTank() { return water; }
    public boolean onGround() { return onGround; }
    public boolean isRunning() { return running; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;

        if (groundCheckTimer > 0) {
            groundCheckTimer--;
        } else {
            // Old code rechecks every tick; a 20-tick cache keeps the 3x3x4 scan cheap.
            onGround = checkGround(level, be.getBlockPos());
            groundCheckTimer = 20;
        }

        running = false;
        lastWaterPerTick = 0;
        if (canOperate() && be.getBlockPos().getY() <= GROUND_HEIGHT && onGround) {
            steam.setAmount(steam.getAmount() - STEAM_PER_OP);
            spent.addInternal(SPENT_PER_OP);
            int added = Math.min(WATER_PER_OP, water.getCapacity() - water.getAmount());
            water.addInternal(added);
            lastWaterPerTick = added;
            running = true;
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    private boolean canOperate() {
        return steam.getAmount() >= STEAM_PER_OP
            && spent.getCapacity() - spent.getAmount() > 0
            && water.getAmount() < water.getCapacity();
    }

    /** Old {@code checkGround}: first layer solid, valid soil >= invalid across the rest. */
    private static boolean checkGround(Level level, BlockPos pos) {
        int valid = 0;
        int invalid = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos below = pos.offset(dx, -1, dz);
                BlockState first = level.getBlockState(below);
                if (!first.isSolidRender(level, below)) return false;
                for (int dy = -1; dy >= -GROUND_DEPTH; dy--) {
                    BlockPos p = pos.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(p);
                    ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
                    if (key != null && VALID_SOILS.contains(key.toString())) valid++;
                    else invalid++;
                }
            }
        }
        return valid >= invalid;
    }

    @Override public IFluidHandler fluidHandler() { return tanks; }
    @Override @Nullable public Fluid fluidType() { return steam.getFluid(); }

    @Override
    public List<Fluid> fluidTypes() {
        return List.of(steam.getFluid(), spent.getFluid(), Fluids.WATER);
    }

    /** Tanks behind this machine's fluid ports (分析/215 S4). */
    private List<HbmFluidTank> fluidTanks() {
        return List.of(steam, spent, water);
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
        List<String> lines = new ArrayList<>(5);
        lines.add("§a→ §fSteam: " + tankLine(steam));
        lines.add("§c← §fSpent Steam: " + tankLine(spent));
        lines.add("§b← §fWater: " + tankLine(water));
        lines.add("§7Ground: " + (onGround ? "§aOK" : "§cNo soil bed")
            + " §7| Y: " + be.getBlockPos().getY() + "/" + GROUND_HEIGHT);
        lines.add("§7State: " + (running ? "§aPumping §7(+" + lastWaterPerTick + " mB/t)"
            : "§8Idle"));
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
        steam.writeTo(tag, "steam");
        spent.writeTo(tag, "spent");
        water.writeTo(tag, "water");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        steam.readFrom(tag, "steam");
        spent.readFrom(tag, "spent");
        water.readFrom(tag, "water");
        if (steam.getFluid() == null) steam.setFluid(fluid("steam"));
        if (spent.getFluid() == null) spent.setFluid(fluid("spentsteam"));
        water.setFluid(Fluids.WATER);
    }

    @Override public boolean renderWorking() { return running; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 0; }

    @Nullable
    private static Fluid fluid(String path) {
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation("hbm1201resource", path));
    }

    private final class Tanks implements HbmFluidStorage {
        @Override public int getTanks() { return 3; }
        @Override public @NotNull FluidStack getFluidInTank(int index) {
            return switch (index) {
                case 0 -> steam.getFluidStack();
                case 1 -> spent.getFluidStack();
                default -> water.getFluidStack();
            };
        }
        @Override public int getTankCapacity(int index) {
            return switch (index) {
                case 0 -> STEAM_CAPACITY;
                case 1 -> SPENT_CAPACITY;
                default -> WATER_CAPACITY;
            };
        }
        @Override public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return index == 0 && steam.isFluidValid(0, stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return steam.fill(resource, action);
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack fromSpent = spent.drain(resource, action);
            return fromSpent.isEmpty() ? water.drain(resource, action) : fromSpent;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack fromSpent = spent.drain(maxDrain, action);
            return fromSpent.isEmpty() ? water.drain(maxDrain, action) : fromSpent;
        }
        @Override public int getTier() { return TANK_TIER; }
        @Override public int getPressure() { return 0; }
        @Override public FluidPriority getPriority() { return FluidPriority.NORMAL; }
        @Override public String name() { return "pump_steam"; }
    }
}
