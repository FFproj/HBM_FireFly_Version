package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Steel scaffold (old BlockScaffold): a thin panel, either vertical (clicked top/bottom)
 * or horizontal (clicked a side). Four colors are registered as separate blocks.
 */
public class ScaffoldBlock extends HorizontalDirectionalBlock {

    public static final BooleanProperty VERTICAL = BooleanProperty.create("vertical");

    private static final VoxelShape HORIZONTAL = Block.box(0, 2, 0, 16, 14, 16);
    private static final VoxelShape VERTICAL_Z = Block.box(0, 0, 2, 16, 16, 14);
    private static final VoxelShape VERTICAL_X = Block.box(2, 0, 0, 14, 16, 16);

    public ScaffoldBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH).setValue(VERTICAL, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VERTICAL);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (clicked == Direction.UP || clicked == Direction.DOWN) {
            return defaultBlockState().setValue(FACING, facing).setValue(VERTICAL, true);
        }
        return defaultBlockState().setValue(FACING, clicked).setValue(VERTICAL, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        if (!state.getValue(VERTICAL)) return HORIZONTAL;
        Direction facing = state.getValue(FACING);
        return facing.getAxis() == Direction.Axis.X ? VERTICAL_X : VERTICAL_Z;
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
