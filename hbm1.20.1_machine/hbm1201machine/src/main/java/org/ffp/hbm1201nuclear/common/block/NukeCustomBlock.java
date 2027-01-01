package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201nuclear.common.blockentity.NukeCustomBlockEntity;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeBlast;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeData;

/**
 * Old {@code NukeCustom}: the free-form warhead. Twenty-seven slots accept any known stage item
 * (see {@link CustomNukeData}); a redstone pulse or the remote detonator fires the highest charged
 * stage.
 *
 * <p>The old falling upgrade ({@code custom_fall}) spawned an {@code EntityFallingNuke}; that
 * entity is not ported yet, so the upgrade is accepted but the bomb detonates in place.</p>
 */
public class NukeCustomBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public NukeCustomBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeCustomBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider provider && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, provider, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        if (level.getBlockEntity(pos) instanceof NukeCustomBlockEntity) {
            explode(level, pos);
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof NukeCustomBlockEntity custom)) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        CustomNukeData.Stats stats = custom.stats();
        if (!stats.armed()) return BombReturnCode.ERROR_MISSING_COMPONENT;
        // Read the upgrade before clear() empties the slots.
        boolean falling = custom.isFalling();

        custom.clear();
        level.removeBlock(pos, false);
        if (falling) {
            // Old custom_fall: the assembled bomb drops and detonates where it lands.
            if (level instanceof net.minecraft.server.level.ServerLevel server) {
                org.ffp.hbm1201nuclear.common.entity.FallingNukeEntity.spawn(server,
                    pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stats);
            }
            return BombReturnCode.TRIGGERED;
        }
        CustomNukeBlast.explode(level, pos, stats);
        return BombReturnCode.DETONATED;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof NukeCustomBlockEntity custom) {
            Containers.dropContents(level, pos, custom.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
