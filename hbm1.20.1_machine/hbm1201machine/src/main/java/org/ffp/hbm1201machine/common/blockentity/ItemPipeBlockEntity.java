package org.ffp.hbm1201machine.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.common.network.nodes.ItemNet;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;

/** Item pipe: a zero-buffer conduit of the item network. */
public class ItemPipeBlockEntity extends BlockEntity {

    public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ITEM_PIPE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            ItemNet.registerPipe(level.dimension(), worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            ItemNet.unregister(level.dimension(), worldPosition);
        }
    }
}
