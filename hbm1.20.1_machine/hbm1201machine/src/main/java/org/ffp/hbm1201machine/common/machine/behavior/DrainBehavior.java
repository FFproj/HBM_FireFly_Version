package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import com.fireflytech.core.api.machine.MachineBehavior;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineStatus;
import com.fireflytech.core.api.machine.MachineStatusLine;
import com.fireflytech.core.api.machine.StatusLineProvider;
import com.fireflytech.core.api.pollution.PollutionSystem;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.fluid.FluidTraits;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fluid drain, ported from {@code TileEntityMachineDrain}: a 2,000 mB generic tank that receives
 * fluid from up to three horizontal ports and dumps it again — the old tile spilled half of its
 * contents every tick.
 *
 * <p>Antimatter blows the machine up (old behaviour). The old {@code FluidTrait.onRelease} spill
 * pollution is applied through {@code PollutionSystem.releaseFluid}. The {@code oil_spill} block for
 * hot, viscous, flammable liquids is still not ported.
 */
public final class DrainBehavior implements MachineBehavior, StatusLineProvider {

    public static final String MACHINE = "machine_drain";
    public static final int CAPACITY = 2_000;

    /** Generic tank in INPUT mode: pipes may fill it, nothing may drain it (the tile spills). */
    private final HbmFluidTank tank =
        new HbmFluidTank((Fluid) null, CAPACITY, 1, HbmFluidTank.Mode.INPUT);

    public HbmFluidTank tank() { return tank; }

    @Override
    public void serverTick(MachineHost be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || tank.isEmpty()) return;
        Fluid fluid = tank.getFluid();

        String legacyId = ResourceFluids.idOf(fluid);
        FluidInfo info = FluidTraits.get(legacyId);
        if (info != null && info.has(FluidInfo.ANTIMATTER)) {
            BlockPos pos = be.getBlockPos();
            level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                10.0F, Level.ExplosionInteraction.TNT);
            return;
        }

        // Old: toSpill = max(fill / 2, 1) every tick, then FluidTrait.onRelease(SPILL, toSpill).
        int spill = Math.max(tank.getAmount() / 2, 1);
        tank.setAmount(tank.getAmount() - spill);
        PollutionSystem.releaseFluid(level, be.getBlockPos(), fluid, spill);
        be.setChanged();
    }

    @Override
    public IFluidHandler fluidHandler() {
        return tank; // Mode.INPUT: pipes may fill, nothing may drain
    }

    /**
     * Connection hint, not the stored fluid: a generic tank must still let pipes attach while it is
     * empty. The IFluidHandler decides what actually enters.
     */
    @Override
    public @Nullable Fluid fluidType() {
        Fluid stored = tank.getFluid();
        if (stored == null) return Fluids.WATER;
        return stored;
    }

    @Override
    public List<Fluid> fluidTypes() {
        return FluidIds.sourceFluids();
    }

    /**
     * Explicit port role (分析/215 S5): the drain only receives and spills on its own, so no pipe
     * may pull fluid out of it.
     */
    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset,
                                       @Nullable Direction side) {
        return FluidPortRole.INPUT;
    }

    /** A typed drain only joins its own fluid graph; an untyped one stays in every network. */
    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        Fluid fluid = tank.getFluid();
        if (fluid == null) return fluidTypes();
        return List.of(fluid);
    }

    @Override
    public List<String> statusLines(MachineHost be) {
        Fluid fluid = tank.getFluid();
        String name = fluid == null ? "Empty"
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return List.of(
            "§b§f" + name + ": " + tank.getAmount() + "/" + tank.getCapacity(),
            "§7Spilling into the world");
    }

    @Override
    public MachineStatusLine statusLine(MachineHost be) {
        return MachineStatusLine.of(tank.getAmount() > 0
            ? MachineStatus.WORKING : MachineStatus.IDLE);
    }

    @Override
    public void save(CompoundTag tag, MachineHost be) {
        tank.writeTo(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag, MachineHost be) {
        tank.readFrom(tag, "tank");
    }
}
