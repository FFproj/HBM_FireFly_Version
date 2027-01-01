package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.List;

/**
 * One typed legacy port cell. {@code dirs} are the canonical (SOUTH-frame) faces the old
 * {@code PortDef.make(x,y,z,dir)} connection used; {@code extra} is reserved for port cells that
 * sit outside the slice manifest (old {@code makeExtra}), populated in Phase 4.
 */
public record PortCell(BlockPos pos, MachinePortType type, List<Direction> dirs, boolean extra) {

    public PortCell {
        pos = pos.immutable();
        dirs = List.copyOf(dirs);
    }

    public boolean allows(MachinePortType requested) {
        return type.allows(requested);
    }
}
