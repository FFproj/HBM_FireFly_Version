package org.ffp.hbm1201machine.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.init.MachinePorts;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A machine whose fluid ports carry their own role/fluid (分析/215 S1).
 *
 * <p>Behaviours implement this to get the shared per-port configuration plumbing: the in-world
 * configurator cycles one port at a time, sneak-right-click opens {@code FluidPortMenu}, and
 * {@code fluidTypesForPort} / {@code fluidPortRole} / {@code fluidHandlerForPort} read the same
 * {@link FluidPortsConfig}. Without an override each port reports the behaviour's default split,
 * so an untouched machine (and every old save) behaves exactly as before.
 */
public interface FluidPortConfigurable {

    /** Mutable overrides; created once per behaviour and saved with the machine. */
    FluidPortsConfig fluidPorts();

    /**
     * Port cells as master-local offsets. Defaults to the declared {@link MachinePorts} table;
     * a machine without a table exposes the single cell at the origin (single-block machines).
     */
    default List<BlockPos> fluidPortCells(MachineHost be) {
        List<BlockPos> declared = MachinePorts.of(be.definition().id());
        if (declared == null || declared.isEmpty()) return List.of(BlockPos.ZERO);
        return declared;
    }

    /** Split applied to a port that has no stored override. */
    default FluidPortsConfig.Setting defaultFluidPortSetting(MachineHost be, BlockPos offset) {
        return FluidPortsConfig.Setting.BOTH;
    }

    /** Effective setting of one port (stored override, else the machine default). */
    default FluidPortsConfig.Setting fluidPortSetting(MachineHost be, BlockPos offset) {
        return fluidPorts().setting(offset, defaultFluidPortSetting(be, offset));
    }

    /** True when {@code offset} is one of this machine's declared port cells. */
    default boolean isFluidPort(MachineHost be, BlockPos offset) {
        return fluidPortCells(be).contains(offset);
    }

    /** UI/in-world hook: set one port. Callers refresh the machine's fluid nodes afterwards. */
    default void setFluidPort(BlockPos offset, FluidPortRole role, @Nullable Fluid fluid) {
        fluidPorts().set(offset, role, fluid);
    }

    default void clearFluidPort(BlockPos offset) {
        fluidPorts().clear(offset);
    }

    /** Cycle one port BOTH → INPUT → OUTPUT → OFF → BOTH; returns the new role. */
    default FluidPortRole cycleFluidPort(MachineHost be, BlockPos offset) {
        FluidPortRole next = FluidPortsConfig.next(fluidPortSetting(be, offset).role());
        setFluidPort(offset, next, fluidForRole(be, offset, next));
        return next;
    }

    /**
     * Fluid a port should serve once set to {@code role}; null leaves the override untyped so the
     * behaviour's tanks decide (the condenser returns spent steam for INPUT and water for OUTPUT).
     */
    @Nullable
    default Fluid fluidForRole(MachineHost be, BlockPos offset, FluidPortRole role) {
        return null;
    }

    /** Fluid shown for a port in the overview; OFF and BOTH ports report null (two fluids). */
    @Nullable
    default Fluid fluidForPort(MachineHost be, BlockPos offset) {
        FluidPortsConfig.Setting setting = fluidPortSetting(be, offset);
        if (setting.role() == FluidPortRole.UNSPECIFIED) return null;
        if (setting.role() == FluidPortRole.BOTH) return null;
        Fluid fluid = setting.fluid();
        if (fluid != null) return fluid;
        return fluidForRole(be, offset, setting.role());
    }

    /**
     * Fluid types a port registers into the network. {@code all} is the machine's full fluid list
     * (used for BOTH ports); OFF ports register nothing, single-role ports register one fluid.
     */
    default List<Fluid> configuredFluidTypes(MachineHost be, BlockPos offset, List<Fluid> all) {
        FluidPortRole role = fluidPortSetting(be, offset).role();
        if (role == FluidPortRole.UNSPECIFIED) return List.of();
        if (role == FluidPortRole.BOTH) return all;
        Fluid fluid = fluidForPort(be, offset);
        if (fluid == null) return List.of();
        return List.of(fluid);
    }
}
