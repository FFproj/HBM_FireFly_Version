package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.blockentity.FlowControlPumpBlockEntity;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Active inline fluid pump (分析/210). Placed as two cells along {@link #FACING}: the placed cell
 * is the <em>output</em> half, the cell behind it is the <em>input</em> half. The two halves are
 * separate network terminals, so the pump bridges two pipe components and can move fluid between
 * pressure layers. Right-click either half opens the output half's configuration GUI.
 */
public class FlowControlPumpBlock extends BaseEntityBlock {

    public enum Part implements StringRepresentable {
        INPUT,
        OUTPUT;

        private final String name = name().toLowerCase(Locale.ROOT);

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Re-entrancy guard for removing the sibling half from onRemove. */
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING =
        ThreadLocal.withInitial(HashSet::new);

    public FlowControlPumpBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f));
        registerDefaultState(stateDefinition.any()
            .setValue(PART, Part.OUTPUT)
            .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlowControlPumpBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.FLOW_CONTROL_PUMP.get(),
            FlowControlPumpBlockEntity::tick);
    }

    // --- placement ----------------------------------------------------------------------------

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos inputPos = context.getClickedPos().relative(facing.getOpposite());
        if (!context.getLevel().getBlockState(inputPos).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, Part.OUTPUT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);
        Part otherPart = part == Part.OUTPUT ? Part.INPUT : Part.OUTPUT;
        BlockPos otherPos = pos.relative(part == Part.OUTPUT
            ? facing.getOpposite() : facing);
        if (!level.getBlockState(otherPos).canBeReplaced()) {
            level.removeBlock(pos, false);
            return;
        }
        level.setBlock(otherPos, defaultBlockState()
            .setValue(FACING, facing).setValue(PART, otherPart), 3);
    }

    // --- interaction --------------------------------------------------------------------------

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        if (level.getBlockEntity(pos) instanceof FlowControlPumpBlockEntity be) {
            FlowControlPumpBlockEntity logic = be.logicHalf();
            if (logic != null) {
                if (player instanceof ServerPlayer serverPlayer) {
                    NetworkHooks.openScreen(serverPlayer, logic,
                        buf -> buf.writeBlockPos(logic.getBlockPos()));
                }
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    // --- teardown / drops ---------------------------------------------------------------------

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            Set<BlockPos> removing = DISMANTLING.get();
            if (removing.add(pos)) {
                try {
                    Direction facing = state.getValue(FACING);
                    Part part = state.getValue(PART);
                    BlockPos otherPos = pos.relative(part == Part.OUTPUT
                        ? facing.getOpposite() : facing);
                    if (level.getBlockState(otherPos).is(this)) {
                        level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), 3);
                    }
                } finally {
                    removing.remove(pos);
                    if (removing.isEmpty()) DISMANTLING.remove();
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
