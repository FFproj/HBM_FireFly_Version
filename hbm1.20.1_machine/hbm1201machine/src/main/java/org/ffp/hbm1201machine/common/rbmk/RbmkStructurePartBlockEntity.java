package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Structure cell entity: only carries the master position the base class already provides. */
public class RbmkStructurePartBlockEntity extends MachinePartBlockEntity {

    public RbmkStructurePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_STRUCTURE_PART.get(), pos, state);
    }
}
