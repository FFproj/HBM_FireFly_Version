package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.ffp.hbm1201machine.common.blockentity.ItemPipeBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * Pneumatic item pipe (N1): a zero-buffer conduit with six visual joints. A side connects to
 * another pipe, an item endpoint, or a machine part that exposes an item handler (the endpoint
 * itself performs the transfer; pipes never touch plain containers directly).
 */
public class ItemPipeBlock extends BaseEntityBlock {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final VoxelShape CORE = Shapes.box(5 / 16.0, 5 / 16.0, 5 / 16.0,
        11 / 16.0, 11 / 16.0, 11 / 16.0);

    public ItemPipeBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.8f).noOcclusion());
        registerDefaultState(stateDefinition.any()
            .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
            .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemPipeBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return computeConnections(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level.isClientSide) return;
        BlockState updated = computeConnections(level, pos, state);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
    }

    private static BlockState computeConnections(Level level, BlockPos pos, BlockState state) {
        return state
            .setValue(NORTH, connects(level, pos, Direction.NORTH))
            .setValue(EAST, connects(level, pos, Direction.EAST))
            .setValue(SOUTH, connects(level, pos, Direction.SOUTH))
            .setValue(WEST, connects(level, pos, Direction.WEST))
            .setValue(UP, connects(level, pos, Direction.UP))
            .setValue(DOWN, connects(level, pos, Direction.DOWN));
    }

    private static boolean connects(Level level, BlockPos pos, Direction direction) {
        BlockPos neighbour = pos.relative(direction);
        if (!level.isLoaded(neighbour)) return false;
        BlockState state = level.getBlockState(neighbour);
        if (state.is(ModBlocks.ITEM_PIPE.get())) return true;
        if (state.getBlock() instanceof ItemEndpointBlock) return true;
        if (state.getBlock() instanceof SlicedMachinePartBlock || state.getBlock() instanceof MachineBlock) {
            BlockEntity be = level.getBlockEntity(neighbour);
            return be != null
                && be.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).isPresent();
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CORE;
    }
}
