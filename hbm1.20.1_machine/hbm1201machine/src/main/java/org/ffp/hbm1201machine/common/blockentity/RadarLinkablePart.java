package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Structural cell of a radar-commandable launcher. The radar linker resolves a click on any frame
 * cell to the owning core, so links are stored against the core instead of a deck/port cell.
 *
 * <p>This is deliberately a tiny interface rather than {@code MachinePartBlockEntity}: that base
 * self-deletes parts whose master is not a {@code MultiblockOwner}, and the launcher cores are not
 * multiblock owners.</p>
 */
public interface RadarLinkablePart {

    /** Owning core position, or {@code null} when the core is not loaded/available. */
    @Nullable
    BlockPos masterPos();
}
