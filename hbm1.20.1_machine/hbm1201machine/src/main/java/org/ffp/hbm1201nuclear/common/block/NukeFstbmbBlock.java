package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
import org.ffp.hbm1201nuclear.common.blockentity.NukeFstbmbBlockEntity;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.entity.NukeCloudMk4Entity;
import org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;

/**
 * Old {@code NukeBalefire}: the Balefire bomb (FSTBMB).
 *
 * <p>Two components arm it: a balefire egg and a spark/trixite battery. The GUI start button
 * begins the old countdown (18000 ticks by default, settable in the GUI to 1-999 seconds);
 * redstone or the detonator detonates it immediately, exactly like 1.7.10
 * ({@code NukeBalefire#explode} never waited for the countdown).</p>
 *
 * <p>The crater is the old {@code ExplosionBalefire} column/ring engine (shared by every nuclear
 * blast since the 2026-11-17 ring scheme), with green balefire flames and the sellafield fallout
 * aftermath. The cloud is the old Torex type 1 (green). Old Balefire had no airburst radiation
 * and no fallout rain; this port keeps the airburst off and adds the fallout aftermath through
 * {@code nuke.balefireFallout} (default true, see {@code ScheduledNukeExplosion}).</p>
 */
public class NukeFstbmbBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public NukeFstbmbBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            // The old TESR model is 2×2×7 blocks and must not occlude neighbours.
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
        return new NukeFstbmbBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof NukeFstbmbBlockEntity bomb) {
                bomb.serverTick(tickLevel, pos);
            }
        };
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
        if (level.getBlockEntity(pos) instanceof NukeFstbmbBlockEntity) {
            explode(level, pos);
        }
    }

    /** Old {@code NukeBalefire#explode(IBomb)}: instant detonation for redstone/detonator. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof NukeFstbmbBlockEntity bomb) || !bomb.isLoaded()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        detonate(level, pos, bomb);
        return BombReturnCode.DETONATED;
    }

    /** Old {@code TileEntityNukeBalefire#explode}: clear slots, remove the block, start the blast. */
    public static void detonate(Level level, BlockPos pos, NukeFstbmbBlockEntity bomb) {
        bomb.clear();
        level.removeBlock(pos, false);

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);

        if (!(level instanceof ServerLevel server)) return;
        int radius = NuclearConfig.balefireRadius;

        // Old EntityNukeTorex.statFacBale(world, x, y, z, 250): statFac(..., type = 1), i.e. the
        // standard TOREX cloud with the green palette. Its own config keeps the generic
        // nuke.cloudStyle from silently downgrading the Balefire cloud to MUKE.
        if (NuclearConfig.balefireCloudStyle == NuclearConfig.CloudStyle.TOREX) {
            NukeTorexEntity cloud = NukeTorexEntity.spawn(server, x, y, z, radius);
            cloud.setTorexType(1);
        } else if (NuclearConfig.balefireCloudStyle == NuclearConfig.CloudStyle.MK4) {
            // Community edition statFacBale: TYPE 1 (green) and the cloud 5 blocks higher.
            NukeCloudMk4Entity.spawn(server, x, y + 5.0D, z, radius, 1);
        } else {
            NukeMukeEntity.spawn(server, x, y, z, radius);
        }

        // Old ExplosionBalefire: the column/ring engine with green flames; no airburst radiation
        // (radiation stays 0). The fallout aftermath is enabled separately by
        // nuke.balefireFallout inside ScheduledNukeExplosion; per-tick dealDamage(2R) is the
        // scheduler's entityDamage path (12.5 * 20 = 250 max).
        ExplosionEngine.detonateScheduled(server, pos, ExplosionSpec
            .builder(ExplosionType.BALEFIRE)
            .radius(radius)
            .crater(false)
            .fire(false)
            .radiation(0.0F)
            .entityDamage(12.5D)
            .spawnCloud(false)
            .build());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof NukeFstbmbBlockEntity bomb) {
            Containers.dropContents(level, pos, bomb.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
