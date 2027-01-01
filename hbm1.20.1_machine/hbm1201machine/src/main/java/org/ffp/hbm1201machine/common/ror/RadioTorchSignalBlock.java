package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/**
 * RTTY torch with an on/off texture and optional redstone output. Sender/receiver/logic use it;
 * the {@code lit} state mirrors {@code lastState > 0} like the old on/off icons.
 */
public abstract class RadioTorchSignalBlock extends RadioTorchBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    protected RadioTorchSignalBlock() {
        super();
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    /** Signal this block emits; receivers/logic return their mapped state. */
    protected int signal(@Nullable BlockEntity be) {
        return 0;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return signal(level.getBlockEntity(pos));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}
