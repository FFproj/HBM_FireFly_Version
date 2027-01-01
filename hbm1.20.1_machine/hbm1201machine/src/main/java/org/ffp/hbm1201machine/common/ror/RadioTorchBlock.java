package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Old {@code RadioTorchBase}: a small, non-solid RTTY torch mounted on the face of a block.
 * {@code FACING} points from the support block towards the torch, matching the old metadata
 * (the side that was clicked). The torch breaks when its support stops implementing the required
 * ROR interface.
 */
public abstract class RadioTorchBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        for (Direction direction : Direction.values()) {
            SHAPES[direction.get3DDataValue()] = shapeFor(direction);
        }
    }

    protected RadioTorchBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(0.1F, 10.0F)
            .sound(SoundType.METAL)
            .noCollission()
            .noOcclusion());
    }

    private static VoxelShape shapeFor(Direction facing) {
        double low = 6.0D / 16.0D;
        double high = 10.0D / 16.0D;
        double tip = 10.0D / 16.0D;
        return switch (facing) {
            case UP -> box(low, 0.0D, low, high, tip, high);
            case DOWN -> box(low, 1.0D - tip, low, high, 1.0D, high);
            case NORTH -> box(low, low, 0.0D, high, high, tip);
            case SOUTH -> box(low, low, 1.0D - tip, high, high, 1.0D);
            case EAST -> box(0.0D, low, low, tip, high, high);
            case WEST -> box(1.0D - tip, low, low, 1.0D, high, high);
        };
    }

    /** True when the block entity behind this torch can serve it (provider or interactive). */
    protected abstract boolean isValidSupport(BlockEntity support);

    /**
     * Support check by position; the ROR torches require a component, while the plain RTTY
     * torches only need a non-air block (old {@code RadioTorchBase#canBlockStay}).
     */
    protected boolean isValidSupport(BlockGetter level, BlockPos supportPos) {
        return isValidSupport(level.getBlockEntity(supportPos));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        // BlockPlaceContext#getClickedPos is the position the torch will occupy; the support
        // is the block behind the clicked face.
        BlockPos supportPos = context.getClickedPos().relative(face.getOpposite());
        if (!isValidSupport(context.getLevel(), supportPos)) return null;
        return defaultBlockState().setValue(FACING, face);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return isValidSupport(level, pos.relative(facing.getOpposite()));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction,
                                  BlockState neighborState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (!canSurvive(state, level, pos)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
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
