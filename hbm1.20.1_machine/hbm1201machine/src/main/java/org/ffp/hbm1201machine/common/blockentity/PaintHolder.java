package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A block entity that can wear another full block's state as paint (old paintable duct/cable). */
public interface PaintHolder {

    @Nullable
    BlockState paint();

    void setPaint(@Nullable BlockState paint);
}
