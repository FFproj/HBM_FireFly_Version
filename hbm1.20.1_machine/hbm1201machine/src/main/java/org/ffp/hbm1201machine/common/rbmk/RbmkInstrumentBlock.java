package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * RTTY panel block with a horizontal front face. The old instruments were directional metadata
 * copies; this property gives the 3D panel renderer a face to attach the dials/lights to.
 *
 * <p>Old {@code RBMKMiniPanelBase} was a 3/4 block: the cube is missing the quarter on the
 * facing side and the instrument panel sits on the exposed surface. This class carries that
 * shape; the panel renderer mounts its models at 0.25 instead of the full-cube 0.5.</p>
 */
public abstract class RbmkInstrumentBlock extends RbmkColumnBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Old mini-panel bounds: full cube minus the quarter toward {@code facing}. */
    public static VoxelShape shapeFor(Direction facing) {
        return switch (facing) {
            case EAST -> box(0.0D, 0.0D, 0.0D, 12.0D, 16.0D, 16.0D);
            case WEST -> box(4.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
            case NORTH -> box(0.0D, 0.0D, 4.0D, 16.0D, 16.0D, 16.0D);
            case SOUTH -> box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 12.0D);
            default -> Shapes.block();
        };
    }

    protected RbmkInstrumentBlock(RbmkColumnKind kind) {
        super(kind);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shapeFor(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,
            context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, LevelAccessor level, BlockPos pos,
                             Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
}
