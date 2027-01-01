package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.Containers;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.NukeBoyBlockEntity;

/**
 * Old {@code NukeBoy} / Little Boy: a five-component bomb. Right-click opens the schematic GUI,
 * a redstone pulse detonates it once all five components are inserted. The blast itself goes
 * through the scheduled nuke engine (old {@code EntityNukeExplosionMK5}), radius 120.
 */
public class NukeBoyBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Old {@code BombConfig.boyRadius}. */
    public static final float RADIUS = 120.0F;

    /** Old {@code EntityNukeExplosionMK5} fallout scale, expressed as centre RAD/s. */
    public static final float RADIATION = 1_200.0F;

    public NukeBoyBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            // Old isOpaqueCube()/renderAsNormalBlock() were both false: the block is a TESR-only
            // model and must not occlude neighbouring faces.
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
        return new NukeBoyBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        // The menu factory reads the block position, so it must be written into the open packet.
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
        if (level.getBlockEntity(pos) instanceof NukeBoyBlockEntity) {
            explode(level, pos);
        }
    }

    /** Old {@code NukeBoy#explode(IBomb)}: the remote detonator's entry point. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof NukeBoyBlockEntity nuke && nuke.isReady()) {
            detonate(level, pos, nuke);
            return BombReturnCode.DETONATED;
        }
        return BombReturnCode.ERROR_MISSING_COMPONENT;
    }

    /**
     * Old {@code NukeBoy#igniteTestBomb}: clear the components, remove the block, detonate.
     *
     * <p>2026-11-17: the user's ring scheme routes every nuclear blast through the old
     * {@code ExplosionBalefire} column engine, so the Little Boy carves the same ring-by-ring
     * column field with vanilla fire. Radiation, fallout and the standard cloud stay its own.</p>
     */
    public static void detonate(Level level, BlockPos pos, NukeBoyBlockEntity nuke) {
        nuke.clear();
        level.removeBlock(pos, false);
        if (!(level instanceof ServerLevel server)) return;
        int radius = org.ffp.hbm1201nuclear.common.config.NuclearConfig.boyRadius;
        ExplosionEngine.detonateScheduled(server, pos,
            ExplosionSpec.builder(ExplosionType.NUKE)
                .radius(radius)
                .radiation(radius * 10.0F)
                .entityDamage(12.5D)
                .build());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos)
            instanceof NukeBoyBlockEntity nuke) {
            Containers.dropContents(level, pos, nuke.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
