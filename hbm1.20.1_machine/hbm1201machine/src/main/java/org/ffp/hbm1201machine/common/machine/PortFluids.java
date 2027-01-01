package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.fluid.FluidSideMode;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fluid set a machine port registers into the network (分析/215 S3).
 *
 * <p>Derived from the port's role and the machine's tanks, so an output port never joins the
 * input fluid's graph (the cooling-tower failure mode) and a BOTH port only joins the fluids the
 * machine can actually hold instead of every source fluid.
 *
 * <p>Fallbacks keep old behaviour for untyped tanks: an INPUT port whose tanks have no type yet
 * uses the machine's legacy list ({@code all}), because the first fill must still be able to
 * arrive; an OUTPUT port registers nothing until a product tank has a type (the block entity
 * re-registers its ports when the tank types change, so the product appears within a second).
 */
public final class PortFluids {

    private PortFluids() {
    }

    /**
     * Machine-wide role implied by the tank set: input tanks only → {@code INPUT}, output tanks
     * only → {@code OUTPUT}, both → {@code BOTH} (分析/215 S4: the old machines expose every tank
     * on every port, i.e. transceivers).
     */
    public static FluidPortRole roleOf(List<HbmFluidTank> tanks) {
        boolean fill = false;
        boolean drain = false;
        for (HbmFluidTank tank : tanks) {
            if (tank == null) continue;
            HbmFluidTank.Mode mode = tank.getMode();
            if (mode != HbmFluidTank.Mode.OUTPUT) fill = true;
            if (mode != HbmFluidTank.Mode.INPUT) drain = true;
        }
        return FluidPortRole.of(fill, drain);
    }

    /**
     * @param role port role (from the behaviour's port configuration)
     * @param tanks every tank the machine exposes through its ports
     * @param all   the behaviour's legacy fluid list (usually {@code fluidTypes()})
     */
    public static List<Fluid> forPort(FluidPortRole role, List<HbmFluidTank> tanks,
                                      List<Fluid> all) {
        if (role == FluidPortRole.UNSPECIFIED) return List.of();
        List<Fluid> inputs = typed(tanks, true);
        List<Fluid> outputs = typed(tanks, false);
        if (role == FluidPortRole.INPUT) {
            if (inputs.isEmpty()) return withoutNulls(all);
            return inputs;
        }
        if (role == FluidPortRole.OUTPUT) {
            return outputs;
        }
        // BOTH: the machine's own fluids from either side; only an all-untyped machine falls back.
        List<Fluid> merged = new ArrayList<>();
        if (inputs.isEmpty()) {
            for (Fluid fluid : all) {
                if (fluid != null && !merged.contains(fluid)) merged.add(fluid);
            }
        } else {
            merged.addAll(inputs);
        }
        for (Fluid fluid : outputs) {
            if (!merged.contains(fluid)) merged.add(fluid);
        }
        return List.copyOf(merged);
    }

    /**
     * Port role for a per-face machine: the tank-set role narrowed by the port's world faces'
     * INPUT/OUTPUT/NONE modes. An unsided query combines every face of the port, and a face query
     * outside the port's declared directions reports the port as closed.
     */
    public static FluidPortRole forFacePorts(FluidPortRole base, List<Direction> worldDirs,
                                             @Nullable Direction side,
                                             Map<Direction, FluidSideMode> modes) {
        if (modes == null) return base;
        if (worldDirs == null || worldDirs.isEmpty()) {
            if (side == null) return base;
            return base.intersect(modeOf(modes, side));
        }
        if (side != null) {
            if (!worldDirs.contains(side)) return FluidPortRole.UNSPECIFIED;
            return base.intersect(modeOf(modes, side));
        }
        boolean fill = false;
        boolean drain = false;
        for (Direction dir : worldDirs) {
            FluidSideMode mode = modes.getOrDefault(dir, FluidSideMode.BOTH);
            fill |= mode.canFill();
            drain |= mode.canDrain();
        }
        return base.intersect(FluidPortRole.of(fill, drain));
    }

    private static FluidPortRole modeOf(Map<Direction, FluidSideMode> modes, Direction side) {
        return modes.getOrDefault(side, FluidSideMode.BOTH).asPortRole();
    }

    private static List<Fluid> withoutNulls(List<Fluid> fluids) {
        List<Fluid> result = new ArrayList<>();
        for (Fluid fluid : fluids) {
            if (fluid != null) result.add(fluid);
        }
        return List.copyOf(result);
    }

    /** Typed fluids of the tanks that can fill (input side) or drain (output side). */
    private static List<Fluid> typed(List<HbmFluidTank> tanks, boolean inputSide) {
        List<Fluid> fluids = new ArrayList<>();
        for (HbmFluidTank tank : tanks) {
            if (tank == null) continue;
            boolean side = inputSide
                ? tank.getMode() != HbmFluidTank.Mode.OUTPUT
                : tank.getMode() != HbmFluidTank.Mode.INPUT;
            if (!side) continue;
            Fluid fluid = tank.getFluid();
            if (fluid == null || fluids.contains(fluid)) continue;
            fluids.add(fluid);
        }
        return fluids;
    }
}
