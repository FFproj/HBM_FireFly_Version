package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.NukeN2BlockEntity;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;

/**
 * Old {@code NukeN2}: the N² Mine. Twelve large explosive charges arm it; there is no second
 * "filled" tier. The old blast uses {@code statFacNoRad}, so only the crater, damage and cloud
 * are spawned (no airburst radiation, no fallout rain).
 */
public class NukeN2Block extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Old {@code BombConfig.n2Radius}; configurable for benchmarking. */
    public static final float DEFAULT_RADIUS = 200.0F;

    public NukeN2Block() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            // The old TESR model is 2×7×2 blocks and must not occlude neighbours.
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
        return new NukeN2BlockEntity(pos, state);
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
        if (level.getBlockEntity(pos) instanceof NukeN2BlockEntity) {
            explode(level, pos);
        }
    }

    /** Old {@code NukeN2#explode(IBomb)}: only the fully charged mine detonates. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof NukeN2BlockEntity n2) || !n2.isReady()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        detonate(level, pos, n2);
        return BombReturnCode.DETONATED;
    }

    /** Old {@code NukeN2#igniteTestBomb}: clear slots, remove the block, start the MK5 blast. */
    public static void detonate(Level level, BlockPos pos, NukeN2BlockEntity n2) {
        n2.clear();
        level.removeBlock(pos, false);

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);

        // statFacNoRad: radiation stays 0, so no airburst and no fallout rain; the crater and
        // entity damage are the same Balefire column/ring path as the other warheads.
        ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(NuclearConfig.n2Radius)
            .radiation(0.0F)
            .entityDamage(12.5D)
            .build());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof NukeN2BlockEntity n2) {
            Containers.dropContents(level, pos, n2.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
