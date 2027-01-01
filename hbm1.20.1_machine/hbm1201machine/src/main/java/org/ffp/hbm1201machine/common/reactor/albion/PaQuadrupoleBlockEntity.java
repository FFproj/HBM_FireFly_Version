package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityPAQuadrupole}: focuses the beam (removes 100 defocus) for 100k FE, using
 * the installed coil's operating range. Exceeding the coil's maximum speed crashes the particle.
 */
public class PaQuadrupoleBlockEntity extends PaBlockEntity {

    public static final long USAGE = 100_000L;
    public static final int FOCUS_GAIN = 100;

    public PaQuadrupoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_QUADRUPOLE.get(), pos, state, 2_500_000L, 2);
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> menuType() {
        return org.ffp.hbm1201machine.common.init.ModMenus.PA_QUADRUPOLE.get();
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return dir == beamDir();
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
        PaCoilItem.Type type = coilType();
        int mult = 1;
        if (type != null && type.quadMin() > particle.momentum) mult = 10;

        if (!isCool()) particle.crash(PaState.CRASH_NOCOOL);
        if (storedEnergy() < USAGE * mult) particle.crash(PaState.CRASH_NOPOWER);
        if (type == null) particle.crash(PaState.CRASH_NOCOIL);
        if (type != null && type.quadMax() < particle.momentum) {
            particle.crash(PaState.CRASH_OVERSPEED);
        }
        if (particle.invalid) return;

        particle.addDistance(3);
        particle.focus(FOCUS_GAIN);
        consumeEnergy(USAGE * mult);
    }

    @Override
    public BlockPos getExitPos(PaParticle particle) {
        return worldPosition.relative(particle.dir);
    }

    @Override
    protected void machineTick() {
        sync();
    }
}
