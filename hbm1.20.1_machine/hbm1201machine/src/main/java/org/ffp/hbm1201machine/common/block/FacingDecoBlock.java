package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.ShapeRotations;
import org.jetbrains.annotations.Nullable;

/**
 * A decorative block with a horizontal facing and no block entity.
 *
 * <p>The optional {@code southShape} is authored in the SOUTH model frame (the same frame as the
 * {@code facing=south} blockstate variant) and rotated with {@link ShapeRotations} so collision and
 * targeting follow the visible small model instead of the full block cube.</p>
 */
public class FacingDecoBlock extends HorizontalDirectionalBlock {

    @Nullable
    private final VoxelShape southShape;
    private final boolean collides;

    public FacingDecoBlock(Properties properties) {
        this(properties, null, true);
    }

    public FacingDecoBlock(Properties properties, @Nullable VoxelShape southShape) {
        this(properties, southShape, true);
    }

    public FacingDecoBlock(Properties properties, @Nullable VoxelShape southShape, boolean collides) {
        super(properties);
        this.southShape = southShape;
        this.collides = collides;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    private VoxelShape shaped(BlockState state) {
        if (southShape == null) return Shapes.block();
        return ShapeRotations.rotateY(southShape, state.getValue(FACING));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return southShape == null ? super.getShape(state, level, pos, context) : shaped(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        if (southShape == null) return super.getCollisionShape(state, level, pos, context);
        return collides ? shaped(state) : Shapes.empty();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,
            context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
