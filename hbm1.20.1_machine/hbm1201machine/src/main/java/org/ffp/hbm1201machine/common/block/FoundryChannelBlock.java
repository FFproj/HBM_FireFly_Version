package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ffp.hbm1201machine.common.init.MachineDef;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ShapeRotations;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryMoldBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundryOutletBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FoundrySlagtapBehavior;

/**
 * Foundry channel with the old block's four connection states (分析/284 §3.5).
 *
 * <p>The old {@code FoundryChannel} had no metadata and derived its shape from the four neighbours:
 * a channel/mold always connects, an outlet/slagtap connects when its own FACING points back at the
 * channel. The old renderer then either extended a 0.5-high arm to the block edge (connected) or
 * drew a short end lip at 0.625 (unconnected). The port keeps FACING for save/API compatibility and
 * adds four <em>local</em> boolean properties (the model is authored in the same SOUTH frame as
 * every other machine and rotated by the blockstate), so this class translates world neighbours to
 * the block's local frame and back.
 */
public class FoundryChannelBlock extends MachineBlock {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    /** aux bit order used by the molten render controller: 1=N, 2=E, 4=S, 8=W (local frame). */
    public static final int BIT_NORTH = 1;
    public static final int BIT_EAST = 2;
    public static final int BIT_SOUTH = 4;
    public static final int BIT_WEST = 8;

    private static final Direction[] HORIZONTAL =
        {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** Local SOUTH-frame shapes, indexed by mask. */
    private static final VoxelShape[] SHAPES = buildShapes();
    /** [facing 2D value][mask] = shape rotated to the block's facing. */
    private static final VoxelShape[][] SHAPES_BY_FACING = buildFacingShapes();

    public FoundryChannelBlock(MachineDef def) {
        super(def);
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            double minX = (mask & BIT_WEST) != 0 ? 0.0D : 0.3125D;
            double maxX = (mask & BIT_EAST) != 0 ? 1.0D : 0.6875D;
            double minZ = (mask & BIT_NORTH) != 0 ? 0.0D : 0.3125D;
            double maxZ = (mask & BIT_SOUTH) != 0 ? 1.0D : 0.6875D;
            shapes[mask] = Shapes.box(minX, 0.0D, minZ, maxX, 0.5D, maxZ);
        }
        return shapes;
    }

    private static VoxelShape[][] buildFacingShapes() {
        VoxelShape[][] shapes = new VoxelShape[4][];
        for (Direction facing : HORIZONTAL) {
            VoxelShape[] row = new VoxelShape[16];
            for (int mask = 0; mask < 16; mask++) {
                row[mask] = ShapeRotations.rotateY(SHAPES[mask], facing);
            }
            shapes[facing.get2DDataValue()] = row;
        }
        return shapes;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        return withConnections(context.getLevel(), context.getClickedPos(), state);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (moved || level.isClientSide) return;
        BlockState updated = withConnections(level, pos, state);
        if (updated != state) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        refreshNeighbours(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.isClientSide) return;
        BlockState updated = withConnections(level, pos, state);
        if (updated != state) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) refreshNeighbours(level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Recompute this cell; used by the behaviour on chunk load to repair old saves. */
    public static void refresh(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof FoundryChannelBlock)) return;
        BlockState updated = withConnections(level, pos, state);
        if (updated != state) level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
    }

    private static void refreshNeighbours(Level level, BlockPos pos) {
        for (Direction dir : HORIZONTAL) {
            BlockPos neighbour = pos.relative(dir);
            if (!level.isLoaded(neighbour)) continue;
            BlockState state = level.getBlockState(neighbour);
            if (!(state.getBlock() instanceof FoundryChannelBlock)) continue;
            BlockState updated = withConnections(level, neighbour, state);
            if (updated != state) level.setBlock(neighbour, updated, Block.UPDATE_CLIENTS);
        }
    }

    private static BlockState withConnections(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.SOUTH;
        return state
            .setValue(NORTH, connects(level, pos, worldOf(Direction.NORTH, facing)))
            .setValue(EAST, connects(level, pos, worldOf(Direction.EAST, facing)))
            .setValue(SOUTH, connects(level, pos, worldOf(Direction.SOUTH, facing)))
            .setValue(WEST, connects(level, pos, worldOf(Direction.WEST, facing)));
    }

    /** Old {@code canConnectTo}: channel/mold always, outlet/slagtap when its FACING points at us. */
    private static boolean connects(BlockGetter level, BlockPos pos, Direction worldDir) {
        BlockState neighbour = level.getBlockState(pos.relative(worldDir));
        Block block = neighbour.getBlock();
        if (block instanceof FoundryChannelBlock) return true;
        if (isMachine(block, FoundryMoldBehavior.MACHINE)) return true;
        if (isMachine(block, FoundryOutletBehavior.MACHINE)
            || isMachine(block, FoundrySlagtapBehavior.MACHINE)) {
            // The outlet's input side is facing.getOpposite(); it faces the channel when FACING ==
            // the direction from the channel to the outlet.
            return neighbour.hasProperty(FACING) && neighbour.getValue(FACING) == worldDir;
        }
        return false;
    }

    private static boolean isMachine(Block block, String id) {
        var object = ModBlocks.MACHINES.get(id);
        return object != null && object.isPresent() && block == object.get();
    }

    /** Local model direction -> world direction, matching the blockstate y rotation. */
    private static Direction worldOf(Direction local, Direction facing) {
        int turns = switch (facing) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
        Direction world = local;
        for (int i = 0; i < turns; i++) world = clockwise(world);
        return world;
    }

    private static Direction clockwise(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.NORTH;
            default -> dir;
        };
    }

    public static int mask(BlockState state) {
        return (state.getValue(NORTH) ? BIT_NORTH : 0)
            | (state.getValue(EAST) ? BIT_EAST : 0)
            | (state.getValue(SOUTH) ? BIT_SOUTH : 0)
            | (state.getValue(WEST) ? BIT_WEST : 0);
    }

    private static VoxelShape shape(BlockState state) {
        Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.SOUTH;
        VoxelShape[] row = SHAPES_BY_FACING[facing.get2DDataValue()];
        return row == null ? SHAPES[mask(state)] : row[mask(state)];
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shape(state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return shape(state);
    }
}
