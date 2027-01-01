package com.fireflytech.core.common.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fireflytech.core.api.machine.MachineDefinition;
import com.fireflytech.core.api.machine.MachineHost;
import com.fireflytech.core.api.machine.MachineShapeProvider;
import com.fireflytech.core.api.world.MultiblockOwner;
import org.jetbrains.annotations.Nullable;

/**
 * Generic horizontal-facing machine block (D24 stage 2). Handles the FACING property, placement,
 * render shape, light transparency and collision/targeting shape. Content modules supply the
 * {@link MachineDefinition}, the block entity type/creation, and a {@link MachineShapeProvider};
 * addons can reuse it without touching the first-party machine registry.
 */
public abstract class AbstractMachineBlock extends BaseEntityBlock implements MultiblockOwner {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final MachineDefinition definition;
    private final MachineShapeProvider shapes;

    protected AbstractMachineBlock(MachineDefinition definition, BlockBehaviour.Properties properties,
                                   MachineShapeProvider shapes) {
        super(properties);
        this.definition = definition;
        this.shapes = shapes;

        BlockState defaultState = stateDefinition.any();
        if (defaultState.hasProperty(FACING)) {
            defaultState = defaultState.setValue(FACING, Direction.NORTH);
        }
        registerDefaultState(defaultState);
    }

    public MachineDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        // OBJ machines must stay light-transparent so neighbouring machine cells do not sample a
        // black light value and render the "black veil" (see 分析/07). Trade-off: no shadow.
        return 0;
    }

    /**
     * Redstone output driven by the behaviour ({@link MachineBehavior#analogOutputSignal}). Lifted
     * to the shared base so addon {@code CoreMachineBlock}s get it too (CMD-303); machines whose
     * behaviour does not override the method report 0.
     */
    @SuppressWarnings("deprecation")
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return signalAt(level, pos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos,
                               Direction side) {
        return signalAt(level, pos);
    }

    private static int signalAt(BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineHost host && host.behavior() != null) {
            return Math.max(0, Math.min(15, host.behavior().analogOutputSignal(host)));
        }
        return 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return shapeFor(state, level, pos, context, true);
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                               CollisionContext context) {
        return shapeFor(state, level, pos, context, false);
    }

    private VoxelShape shapeFor(BlockState state, BlockGetter level, BlockPos pos,
                                CollisionContext context, boolean collision) {
        Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
        VoxelShape shape = shapes.shape(facing);
        if (shape != null) return shape;
        return collision
            ? super.getCollisionShape(state, level, pos, context)
            : super.getShape(state, level, pos, context);
    }
}
