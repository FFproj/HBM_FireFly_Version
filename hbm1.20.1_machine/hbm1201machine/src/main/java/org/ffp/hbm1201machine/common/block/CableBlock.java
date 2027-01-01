package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import com.fireflytech.core.api.energy.CableTier;
import com.fireflytech.core.api.machine.MachineHost;
import org.ffp.hbm1201machine.common.blockentity.CableBlockEntity;
import org.ffp.hbm1201machine.common.blockentity.SlicedMachinePartBlockEntity;
import org.ffp.hbm1201machine.common.init.MachinePortType;
import org.ffp.hbm1201machine.common.init.MachinePortViews;
import org.ffp.hbm1201machine.common.init.SliceManifests;
import org.jetbrains.annotations.Nullable;

/**
 * FE cable. A passive six-way conduit between generators, machines and foreign energy blocks;
 * right-click to confirm its tier and throughput. It holds no buffer — energy is settled across the
 * network by the core {@code EnergyNet}. The shape/model follows the same multipart rule as the
 * fluid/item pipes, so a cable visibly meets every block that can actually exchange energy.
 */
public class CableBlock extends BaseEntityBlock {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final BooleanProperty[] CONNECTIONS =
        {NORTH, EAST, SOUTH, WEST, UP, DOWN};
    private static final Direction[] DIRECTIONS =
        {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN};

    private static final VoxelShape CORE = Shapes.box(5 / 16.0, 5 / 16.0, 5 / 16.0,
        11 / 16.0, 11 / 16.0, 11 / 16.0);
    /** Six boolean properties -> 64 precomputed shapes (core + connected arms). */
    private static final VoxelShape[] SHAPES = buildShapes();

    private final CableTier tier;

    public CableBlock(CableTier tier) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f).noOcclusion());
        this.tier = tier;
        registerDefaultState(stateDefinition.any()
            .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
            .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    public CableTier tier() {
        return tier;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableBlockEntity(pos, state);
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
        updateConnections(level, pos);
        if (level.getBlockEntity(pos) instanceof CableBlockEntity cable) {
            cable.refreshForeignNeighbors();
        }
    }

    /** Recompute the six visual/connection properties (also used on block-entity load). */
    public void updateConnections(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CableBlock)) return;
        BlockState updated = computeConnections(level, pos, state);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
    }

    private static BlockState computeConnections(Level level, BlockPos pos, BlockState state) {
        BlockState result = state;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            result = result.setValue(CONNECTIONS[i], connects(level, pos, DIRECTIONS[i]));
        }
        return result;
    }

    private static boolean connects(Level level, BlockPos pos, Direction direction) {
        BlockPos neighbour = pos.relative(direction);
        if (!level.isLoaded(neighbour)) return false;
        if (level.getBlockState(neighbour).getBlock() instanceof CableBlock) return true;

        BlockState neighbourState = level.getBlockState(neighbour);
        // Fluid-only legacy ports and wrong faces must not accept cables. Check the typed table
        // and the old connDir explicitly; the unsided capability fallback would otherwise see
        // the master's energy buffer.
        if (neighbourState.getBlock() instanceof SlicedMachinePartBlock part) {
            Direction facing = neighbourState.hasProperty(SlicedMachinePartBlock.FACING)
                ? neighbourState.getValue(SlicedMachinePartBlock.FACING) : Direction.SOUTH;
            if (level.getBlockEntity(neighbour) instanceof SlicedMachinePartBlockEntity be
                && be.getOffset() != null
                && !MachinePortViews.allowsFace(part.machine(), be.getOffset(),
                MachinePortType.ENERGY, direction.getOpposite(), facing)) {
                return false;
            }
        } else if (neighbourState.getBlock() instanceof MachineBlock machine) {
            String name = machine.def().name();
            if (SliceManifests.CELLS.containsKey(name)) {
                Direction facing = neighbourState.hasProperty(MachineBlock.FACING)
                    ? neighbourState.getValue(MachineBlock.FACING) : Direction.SOUTH;
                if (!MachinePortViews.allowsFace(name, BlockPos.ZERO,
                    MachinePortType.ENERGY, direction.getOpposite(), facing)) {
                    return false;
                }
            }
        }

        BlockEntity be = level.getBlockEntity(neighbour);
        if (be == null) return false;
        Direction sideTowardCable = direction.getOpposite();
        if (be.getCapability(ForgeCapabilities.ENERGY, sideTowardCable).isPresent()) return true;
        // HBM machines/parts decide connectivity per face (分析/243); the unsided fallback would
        // defeat that, so only foreign blocks get it.
        if (be instanceof MachineHost
            || be instanceof com.fireflytech.core.api.machine.MachineFaceAuthority) {
            return false;
        }
        return be.getCapability(ForgeCapabilities.ENERGY, null).isPresent();
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[connectionMask(state)];
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return SHAPES[connectionMask(state)];
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        player.displayClientMessage(Component.literal(
            "Cable " + tier.name() + " — max " + tier.transferPerTick() + " FE/t (no loss)"), false);
        return InteractionResult.SUCCESS;
    }

    private static int connectionMask(BlockState state) {
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.getValue(CONNECTIONS[i])) mask |= 1 << i;
        }
        return mask;
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[1 << CONNECTIONS.length];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = CORE;
            for (int i = 0; i < CONNECTIONS.length; i++) {
                if ((mask & (1 << i)) != 0) shape = Shapes.or(shape, arm(DIRECTIONS[i]));
            }
            shapes[mask] = shape;
        }
        return shapes;
    }

    private static VoxelShape arm(Direction direction) {
        return switch (direction) {
            case NORTH -> Shapes.box(5 / 16.0, 5 / 16.0, 0.0, 11 / 16.0, 11 / 16.0, 5 / 16.0);
            case SOUTH -> Shapes.box(5 / 16.0, 5 / 16.0, 11 / 16.0, 11 / 16.0, 11 / 16.0, 1.0);
            case EAST -> Shapes.box(11 / 16.0, 5 / 16.0, 5 / 16.0, 1.0, 11 / 16.0, 11 / 16.0);
            case WEST -> Shapes.box(0.0, 5 / 16.0, 5 / 16.0, 5 / 16.0, 11 / 16.0, 11 / 16.0);
            case UP -> Shapes.box(5 / 16.0, 11 / 16.0, 5 / 16.0, 11 / 16.0, 1.0, 11 / 16.0);
            case DOWN -> Shapes.box(5 / 16.0, 0.0, 5 / 16.0, 11 / 16.0, 5 / 16.0, 11 / 16.0);
        };
    }
}
