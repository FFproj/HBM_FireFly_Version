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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.ComponentNukeBlockEntity;
import org.ffp.hbm1201nuclear.common.explosion.FleijaScheduler;
import com.fireflytech.core.api.explosion.ExplosionEngine;
import org.ffp.hbm1201nuclear.common.explosion.SoliniumScheduler;
import org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec;

import java.util.function.Supplier;

/**
 * Shared block for the classic component-filling warheads (old {@code NukeGadget},
 * {@code NukeMan}, {@code NukeMike}, {@code NukeFleija}, {@code NukeSolinium}).
 *
 * <p>Behaviour is exactly the old one: right-click opens the schematic GUI, a redstone pulse
 * detonates the bomb once {@code isReady()} (or {@code isFilled()} for Ivy Mike's optional
 * deuterium stage), the components are consumed and the block disappears. The only per-bomb data
 * is the {@link ComponentNukeSpec}.</p>
 */
public class ComponentNukeBlock extends BaseEntityBlock implements IBomb {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final ComponentNukeSpec spec;
    private final Supplier<BlockEntityType<ComponentNukeBlockEntity>> blockEntityType;

    public ComponentNukeBlock(ComponentNukeSpec spec,
                              Supplier<BlockEntityType<ComponentNukeBlockEntity>> blockEntityType) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            // Old getRenderType() was -1 and isOpaqueCube() false: TESR-only hulls must not
            // occlude neighbouring faces.
            .noOcclusion());
        this.spec = spec;
        this.blockEntityType = blockEntityType;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ComponentNukeSpec spec() {
        return spec;
    }

    public BlockEntityType<ComponentNukeBlockEntity> blockEntityType() {
        return blockEntityType.get();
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
        return new ComponentNukeBlockEntity(pos, state);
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
        if (level.getBlockEntity(pos) instanceof ComponentNukeBlockEntity) {
            explode(level, pos);
        }
    }

    /** Old {@code Nuke*#explode(IBomb)}: filled load first, then the mandatory load. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ComponentNukeBlockEntity nuke)) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        if (nuke.isFilled()) {
            detonate(level, pos, nuke, spec.filledRadius());
            return BombReturnCode.DETONATED;
        }
        if (nuke.isReady()) {
            detonate(level, pos, nuke, spec.readyRadius());
            return BombReturnCode.DETONATED;
        }
        return BombReturnCode.ERROR_MISSING_COMPONENT;
    }

    /**
     * Old {@code Nuke*#igniteTestBomb}: clear the components, remove the block and start the
     * paced blast. Every nuclear blast uses the Balefire column/ring crater (ring scheme); the
     * radiation follows the same {@code radius × 10} convention as the other warheads, except
     * F.L.E.I.J.A., whose old MK3 blast had {@code waste = false}.
     */
    public static void detonate(Level level, BlockPos pos, ComponentNukeBlockEntity nuke, int radius) {
        nuke.clear();
        level.removeBlock(pos, false);
        if (!(level instanceof ServerLevel server)) return;

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
            1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);

        // Old The Blue Rinse was an MK3 blast that only erased vegetation and irradiated
        // entities; it carved no crater and produced no fallout.
        if (nuke.spec().style() == ComponentNukeSpec.BlastStyle.SOLINIUM) {
            SoliniumScheduler.schedule(server, pos, radius);
            return;
        }

        ExplosionSpec spec = explosionSpecFor(nuke.spec(), radius);

        // Old F.L.E.I.J.A. was an MK3 sphere (waste=false), not the Balefire column engine.
        if (nuke.spec().style() == ComponentNukeSpec.BlastStyle.FLEIJA) {
            FleijaScheduler.schedule(server, pos, radius, spec);
            return;
        }

        ExplosionEngine.detonateScheduled(server, pos, spec);
    }

    /**
     * Blast spec of a standard warhead. Old Fleija ran through {@code statFacFleija} with
     * {@code waste = false}: it had no airburst radiation and spawned no fallout rain, pollution
     * ring or Glowing One conversion. A radiation-free spec makes
     * {@code ScheduledNukeExplosion.wantsFallout} false, which disables all of those. Fleija now
     * uses {@link FleijaScheduler} for the sphere carve and spawns its own cloud, so its spec
     * also opts out of the generic mushroom-cloud callback.
     */
    public static ExplosionSpec explosionSpecFor(ComponentNukeSpec spec, int radius) {
        ExplosionSpec.Builder builder = ExplosionSpec.builder(ExplosionType.NUKE)
            .radius(radius)
            .entityDamage(12.5D);
        if (spec.style() == ComponentNukeSpec.BlastStyle.FLEIJA) {
            return builder.radiation(0.0F).spawnCloud(false).build();
        }
        return builder.radiation(radius * 10.0F).build();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof ComponentNukeBlockEntity nuke) {
            Containers.dropContents(level, pos, nuke.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
