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

/** Brick chimney: captures fly ash only; plume at y+12 (old RenderChimneyBrick). */
public final class BrickChimneyBehavior extends ChimneyBehavior {

    public static final String MACHINE = "chimney_brick";

    @Override
    protected boolean capturesSoot() {
        return false;
    }

    @Override
    protected int plumeHeight() {
        return 12;
    }

    @Override
    protected SimpleParticleType plumeParticle() {
        return ModParticles.CHIMNEY_PLUME.get();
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
