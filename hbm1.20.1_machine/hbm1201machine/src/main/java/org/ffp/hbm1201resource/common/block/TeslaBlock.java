package org.ffp.hbm1201resource.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201resource.common.blockentity.TeslaBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 1090: old {@code MachineTesla} ({@code tesla}). The 100k FE buffer and the arc discharge live
 * in {@link TeslaBlockEntity}. The old OBJ coil renderer is not ported; the block keeps its
 * cube_all placeholder model for now.
 */
public class TeslaBlock extends BaseEntityBlock {

    public TeslaBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // 1093: drawn by TeslaRenderer from tesla.obj; the cube_all placeholder is not rendered.
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TeslaBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof TeslaBlockEntity tesla) {
                TeslaBlockEntity.serverTick(lvl, pos, st, tesla);
            }
        };
    }
}
