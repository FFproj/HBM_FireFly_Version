package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * RBMK 7x7 projection display. Like the old version there is no GUI: the RBMK tool links a column
 * and sets the target, and rotates the panel (sneak).
 */
public class RbmkDisplayBlock extends RbmkInstrumentBlock {

    public RbmkDisplayBlock() {
        super(RbmkColumnKind.INSTRUMENT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkDisplayBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof RbmkDisplayBlockEntity display) {
                RbmkDisplayBlockEntity.tick(tickLevel, pos, tickState, display);
            }
        };
    }
}
