package org.ffp.hbm1201resource.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 1090: old {@code BlockChain} / CE {@code BlockChain} ({@code dungeon_chain}). A climbable
 * decorative chain that hangs from the block above (old meta 0) or lies flat against a wall
 * (old meta 2..5), switches to the {@code chain_end} model when the block below does not hold
 * it, has no collision and is waterloggable (CE 1.20 port addition).
 */
public class DungeonChainBlock extends Block implements SimpleWaterloggedBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty WALL = BooleanProperty.create("wall");
    public static final BooleanProperty END = BooleanProperty.create("end");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public DungeonChainBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH).setValue(WALL, false).setValue(END, false)
            .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WALL, END, WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        double minY = state.getValue(END) ? 4.0D : 0.0D;
        if (!state.getValue(WALL)) {
            return Shapes.box(6 / 16D, minY / 16D, 6 / 16D, 10 / 16D, 1.0D, 10 / 16D);
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> Shapes.box(6 / 16D, minY / 16D, 0.0D, 10 / 16D, 1.0D, 2 / 16D);
            case WEST -> Shapes.box(14 / 16D, minY / 16D, 6 / 16D, 1.0D, 1.0D, 10 / 16D);
            case EAST -> Shapes.box(0.0D, minY / 16D, 6 / 16D, 2 / 16D, 1.0D, 10 / 16D);
            default -> Shapes.box(6 / 16D, minY / 16D, 14 / 16D, 10 / 16D, 1.0D, 1.0D);
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }

    private static boolean sturdy(LevelReader level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, face);
    }

    /** Old {@code isSideSolid(below, UP) || (below is this chain with the same attachment)}. */
    private static boolean heldBelow(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos below = pos.below();
        if (sturdy(level, below, Direction.UP)) return true;
        BlockState other = level.getBlockState(below);
        return other.is(state.getBlock()) && sameAttachment(other, state);
    }

    private static boolean sameAttachment(BlockState a, BlockState b) {
        return a.getValue(WALL) == b.getValue(WALL)
            && (!a.getValue(WALL) || a.getValue(FACING) == b.getValue(FACING));
    }

    private static BlockState withEnd(LevelReader level, BlockPos pos, BlockState state) {
        boolean end = !heldBelow(level, pos, state);
        return state.getValue(END) == end ? state : state.setValue(END, end);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState state = null;
        if (side.getAxis().isHorizontal()
            && sturdy(level, pos.relative(side.getOpposite()), side)) {
            state = defaultBlockState().setValue(WALL, true).setValue(FACING, side);
        }
        if (state == null) {
            BlockState above = level.getBlockState(pos.above());
            if (above.is(this)) {
                state = above;
            } else if (sturdy(level, pos.above(), Direction.DOWN)) {
                state = defaultBlockState();
            }
        }
        if (state == null) {
            for (Direction facing : new Direction[]{Direction.NORTH, Direction.SOUTH,
                Direction.WEST, Direction.EAST}) {
                if (sturdy(level, pos.relative(facing.getOpposite()), facing)) {
                    state = defaultBlockState().setValue(WALL, true).setValue(FACING, facing);
                    break;
                }
            }
        }
        if (state == null) return null;
        FluidState fluid = level.getFluidState(pos);
        if (fluid.getType() == Fluids.WATER) {
            state = state.setValue(WATERLOGGED, true);
        }
        return withEnd(level, pos, state);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false)
            : super.getFluidState(state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (sturdy(level, pos.above(), Direction.DOWN)
            || level.getBlockState(pos.above()).is(this)) {
            return true;
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            if (sturdy(level, pos.relative(facing.getOpposite()), facing)) return true;
        }
        return false;
    }

    private boolean isHeld(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        if (above.is(this) && sameAttachment(above, state)) return true;
        if (sturdy(level, pos.above(), Direction.DOWN) && !state.getValue(WALL)) return true;
        if (state.getValue(WALL)) {
            Direction facing = state.getValue(FACING);
            return sturdy(level, pos.relative(facing.getOpposite()), facing);
        }
        return false;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return withEnd(level, pos, state);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                               BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, block, fromPos, moving);
        if (level.isClientSide()) return;
        if (!isHeld(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !state.getValue(WATERLOGGED) && fluid == Fluids.WATER;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state,
                               FluidState fluidState) {
        if (state.getValue(WATERLOGGED) || fluidState.getType() != Fluids.WATER) return false;
        level.setBlock(pos, state.setValue(WATERLOGGED, true), 3);
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return true;
    }

    @Override
    public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!state.getValue(WATERLOGGED)) return ItemStack.EMPTY;
        level.setBlock(pos, state.setValue(WATERLOGGED, false), 3);
        return new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET);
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
