package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidPriority;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineIoMode;
import org.ffp.hbm1201machine.common.menu.FluidTankMenu;

/**
 * Fluid tank machine ({@code machine_fluidtank}), ported from the old
 * {@code TileEntityMachineFluidTank}: 256,000 mB capacity. The tank is a fluid-net receiver and a
 * provider (it can both fill and drain), and exposes a Forge {@code IFluidHandler} for interop with
 * other mods' pipes. The tank itself is generic (water/lava + buckets/identifier); its HBM fluid
 * network registration is still the water net in N2a, while the pipe multi-fluid pass is N2b.
 */
public final class FluidTankBehavior implements MachineBehavior,
    com.fireflytech.core.api.render.MachineRenderStateSource {

    public static final String MACHINE = "machine_fluidtank";
    public static final int CAPACITY = 256_000;
    public static final int TIER = 2;

    /** Generic tank: its fluid type is selected with the identifier item while empty. */
    private final HbmFluidTank tank = new HbmFluidTank(CAPACITY, TIER);

    private int lastAmount = -1;
    private int lastPressure = -1;
    private boolean dirty;

    public HbmFluidTank tank() {
        return tank;
    }

    // --- MachineRenderStateSource: drives the FLUID fill surface (render/machines/…json) ---

    @Override public boolean renderWorking() { return false; }
    @Override public int renderProgress() { return 0; }
    @Override public int renderDuration() { return 1; }

    @Override
    public float renderFill() {
        return tank.getCapacity() <= 0 ? 0.0F
            : Math.min(1.0F, (float) tank.getAmount() / tank.getCapacity());
    }

    @Override
    public net.minecraft.resources.ResourceLocation renderFluidType() {
        Fluid fluid = tank.getFluid();
        return fluid == null ? null
            : net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid);
    }

    @Override
    public int renderFluidColor() {
        return LiquefactorBehavior.fluidColor(tank.getFluid());
    }

    public int pressure() {
        return tank.getPressure();
    }

    /** Switch the type only while empty; returns false when it still holds fluid. */
    public boolean setFluidType(Fluid type) {
        if (!tank.isEmpty()) return false;
        tank.setFluid(type);
        return true;
    }

    /**
     * Pressure is a storage dimension (0-5). Like the old tanks, changing it clears the contents,
     * so only allow it while empty. This turns the generic storage tank into a pressure vessel for
     * high-pressure fluids; capacity stays mB at that pressure.
     */
    public boolean setPressure(int pressure) {
        if (!tank.isEmpty()) return false;
        tank.setPressure(pressure);
        return true;
    }

    @Override
    public void serverTick(MachineHost be) {
        // The fluid net fills/drains the tank through the IFluidHandler; mark the chunk dirty when
        // the amount actually changes.
        int amount = tank.getAmount();
        if (amount != lastAmount) {
            lastAmount = amount;
            be.setChanged();
        }
        int pressure = tank.getPressure();
        if (pressure != lastPressure) {
            lastPressure = pressure;
            be.setChanged();
        }
        if (dirty) {
            be.setChanged();
            dirty = false;
        }
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tank;
    }

    @Override
    public IFluidHandler fluidHandler(Direction side) {
        // The master applies MachineFaceConfig (NONE/IN/OUT/BOTH) around this handler; the
        // behaviour only supplies the storage (分析/536 P2 removes the parallel side map).
        return tank;
    }

    @Override
    public Fluid fluidType() {
        return Fluids.WATER;
    }

    @Override
    public java.util.List<Fluid> fluidTypes() {
        // A generic tank is a terminal in every registered fluid network; its IFluidHandler decides
        // whether a given fluid can actually enter/leave (selected type / output mode).
        return com.fireflytech.core.api.fluid.FluidIds.sourceFluids();
    }

    /**
     * Explicit port role (分析/215 S2): the storage tank stores both ways, narrowed by the face's
     * NONE/INPUT/OUTPUT/BOTH mode. An unsided query returns the tank mode (both ways).
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @org.jetbrains.annotations.Nullable Direction side) {
        // The per-face override is applied by MachineBlockEntity.portRole before this default.
        return tank.getMode().asPortRole();
    }

    /**
     * A typed tank only joins its own fluid graph; an untyped one stays in every network so that it
     * can receive its first fill (the identifier types it while empty).
     */
    @Override
    public java.util.List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return fluidTypes();
        return java.util.List.of(fluid);
    }

    @Override
    public boolean hasMenu() {
        return true;
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, MachineHost be) {
        return new FluidTankMenu(windowId, inventory, (MachineBlockEntity) be);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tank.writeTo(tag, "tank");
        tag.putByte("tankPriority", (byte) tank.getPriority().ordinal());
        // Per-face modes live in MachineFaceConfig (saved by the block entity), not here.
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        tank.readFrom(tag, "tank");
        if (tag.contains("tankPriority")) {
            int priority = tag.getByte("tankPriority");
            tank.setPriority(priority >= 0 && priority < FluidPriority.values().length
                ? FluidPriority.values()[priority] : FluidPriority.NORMAL);
        } else {
            tank.setPriority(FluidPriority.NORMAL);
        }
        // Migrate the old behaviour-owned side_* map into the unified face config once. The
        // behaviour itself no longer owns per-face state (分析/536 P2).
        if (be.faceConfig() == null) return;
        for (Direction direction : Direction.values()) {
            String key = "side_" + direction.getSerializedName();
            if (!tag.contains(key)) continue;
            FluidSideMode mode;
            try {
                mode = FluidSideMode.valueOf(tag.getString(key));
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            be.faceConfig().set(BlockPos.ZERO, direction,
                com.fireflytech.core.api.machine.MachineCapability.FLUID,
                MachineIoMode.fromFluidSideMode(mode));
        }
    }
}
