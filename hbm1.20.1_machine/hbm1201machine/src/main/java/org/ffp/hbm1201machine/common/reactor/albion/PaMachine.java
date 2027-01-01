package org.ffp.hbm1201machine.common.reactor.albion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code IParticleUser}. Implemented by every accelerator component block entity. The port
 * collapses the old dummyable shells to one block per component, so the particle enters at the
 * component's own position and leaves at the adjacent cell returned by {@link #getExitPos}.
 */
public interface PaMachine {

    boolean canParticleEnter(PaParticle particle, Direction dir, BlockPos pos);

    void onEnter(PaParticle particle, Direction dir);

    @Nullable
    BlockPos getExitPos(PaParticle particle);
}
