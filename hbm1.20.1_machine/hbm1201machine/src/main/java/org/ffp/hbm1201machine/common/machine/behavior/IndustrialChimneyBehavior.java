package org.ffp.hbm1201machine.common.machine.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.api.fluid.FluidPortRole;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.init.ModParticles;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Industrial chimney: captures fly ash and soot; plume at y+22 (old RenderChimneyIndustrial). */
public final class IndustrialChimneyBehavior extends ChimneyBehavior {

    public static final String MACHINE = "chimney_industrial";

    @Override
    protected boolean capturesSoot() {
        return true;
    }

    @Override
    protected int plumeHeight() {
        return 22;
    }

    @Override
    protected SimpleParticleType plumeParticle() {
        return ModParticles.CHIMNEY_PLUME_INDUSTRIAL.get();
    }

    @Override
    public FluidPortRole fluidPortRole(MachineHost be, BlockPos offset, @Nullable Direction side) {
        return super.fluidPortRole(be, offset, side);
    }

    @Override
    public List<Fluid> fluidTypesForPort(MachineHost be, BlockPos offset) {
        return super.fluidTypesForPort(be, offset);
    }
}
