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
import org.ffp.hbm1201nuclear.common.blockentity.NukeTsarBlockEntity;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;

/**
 * Old {@code NukeTsar}: the 6-slot Tsar Bomba.
 *
 * <p>The bomb is armed by four explosive lens arrays and one plutonium core, which yields the old
 * {@code BombConfig.manRadius} (175). The optional Tsar core in slot 5 raises the yield to
 * {@code BombConfig.tsarRadius} (500). There is no countdown: a redstone pulse or the remote
 * detonator fires it immediately, exactly like 1.7.10.</p>
 *
 * <p>Both radii are configurable ({@code nuke.tsarManRadius}, {@code nuke.tsarRadius}). The full
 * 500 streams its crater from the first tick (the fallback in {@code ScheduledNukeExplosion}), but
 * the complete ray spiral still takes roughly 6.5 minutes at 20 TPS; lower the radius to benchmark
 * the engine.</p>
 */
public class NukeTsarBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Old {@code BombConfig.manRadius}, overridable through config. */
    public static final float DEFAULT_MAN_RADIUS = 175.0F;

    /** Old {@code BombConfig.tsarRadius}, overridable through config. */
    public static final float DEFAULT_TSAR_RADIUS = 500.0F;

    public NukeTsarBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            // Old isOpaqueCube()/renderAsNormalBlock() were both false: the OBJ is taller and
            // longer than one block and must not occlude neighbouring faces.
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
        return new NukeTsarBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        // Old onBlockActivated returned false while sneaking, letting the held item act instead.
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
        if (level.getBlockEntity(pos) instanceof NukeTsarBlockEntity) {
            explode(level, pos);
        }
    }

    /** Old {@code NukeTsar#explode(IBomb)}: filled first, then the plain plutonium load. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof NukeTsarBlockEntity tsar)) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        if (tsar.isFilled()) {
            detonate(level, pos, tsar, NuclearConfig.tsarRadius);
            return BombReturnCode.DETONATED;
        }
        if (tsar.isReady()) {
            detonate(level, pos, tsar, NuclearConfig.tsarManRadius);
            return BombReturnCode.DETONATED;
        }
        return BombReturnCode.ERROR_MISSING_COMPONENT;
    }

    /**
     * Old {@code NukeTsar#igniteTestBomb}: clear the slots, remove the block, start the paced
     * blast. The crater is the Balefire column/ring engine (ring scheme, 2026-11-17).
     */
    public static void detonate(Level level, BlockPos pos, NukeTsarBlockEntity tsar, int radius) {
        tsar.clear();
        level.removeBlock(pos, false);

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);

        // Old MK5 radiate() uses a fixed 2.5e6 numerator; spec.radiation only enables it, and
        // entityDamage 12.5 × 20 = the old 250 max damage per tick.
        ExplosionEngine.detonateScheduled(level, pos, ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(radius)
            .radiation(radius * 10.0F)
            .entityDamage(12.5D)
            .build());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof NukeTsarBlockEntity tsar) {
            Containers.dropContents(level, pos, tsar.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
