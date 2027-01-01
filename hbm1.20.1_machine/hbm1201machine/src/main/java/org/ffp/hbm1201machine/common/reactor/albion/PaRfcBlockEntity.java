package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/**
 * Old {@code TileEntityPARFC}: radio frequency cavity. Adds 100 momentum and 100 defocus for
 * 250k FE, provided the coolant loop is cold enough.
 */
public class PaRfcBlockEntity extends PaBlockEntity {

    public static final long USAGE = 250_000L;
    public static final int MOMENTUM_GAIN = 100;
    public static final int DEFOCUS_GAIN = 100;

    public PaRfcBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_RFC.get(), pos, state, 1_000_000L, 1);
    }

    @Override
    public net.minecraft.world.inventory.MenuType<?> menuType() {
        return org.ffp.hbm1201machine.common.init.ModMenus.PA_RFC.get();
    }

    @Override
    public boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos) {
        return dir == beamDir();
    }

    @Override
    public void onEnter(PaParticle particle, Direction dir) {
        if (!isCool()) particle.crash(PaState.CRASH_NOCOOL);
        if (storedEnergy() < USAGE) particle.crash(PaState.CRASH_NOPOWER);
        if (particle.invalid) return;

        particle.addDistance(9);
        particle.momentum += MOMENTUM_GAIN;
        particle.defocus(DEFOCUS_GAIN);
        consumeEnergy(USAGE);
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
