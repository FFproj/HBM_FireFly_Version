package org.ffp.hbm1201nuclear.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import com.fireflytech.core.api.explosion.ExplosionSpec;
import com.fireflytech.core.api.explosion.ExplosionType;
import org.ffp.hbm1201nuclear.common.blockentity.NukePrototypeBlockEntity;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.explosion.FleijaScheduler;
import org.ffp.hbm1201nuclear.common.init.ModItems;

/**
 * Old {@code NukePrototype}: fourteen components in a fixed order, fired with the igniter.
 *
 * <p>Right-click with the {@code igniter} fires a ready warhead; any other right-click opens the
 * GUI. A redstone pulse also fires it when ready. The blast is the old F.L.E.I.J.A. sphere
 * ({@code statFacFleija}) with the prototype radius from the config.</p>
 */
public class NukePrototypeBlock extends BaseEntityBlock implements IBomb {

    public NukePrototypeBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 200.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        registerDefaultState(stateDefinition.any());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukePrototypeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.IGNITER.get())) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            return explode(level, pos) == BombReturnCode.DETONATED
                ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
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
        explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof NukePrototypeBlockEntity prototype)
            || !prototype.isReady()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        prototype.clear();
        level.removeBlock(pos, false);
        if (level instanceof ServerLevel server) {
            int radius = NuclearConfig.prototypeRadius;
            FleijaScheduler.schedule(server, pos, radius,
                ExplosionSpec.builder(ExplosionType.NUKE)
                    .radius(radius)
                    .radiation(0.0F)
                    .entityDamage(12.5D)
                    .spawnCloud(false)
                    .build());
        }
        return BombReturnCode.DETONATED;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!state.is(newState.getBlock())
            && level.getBlockEntity(pos) instanceof NukePrototypeBlockEntity prototype) {
            Containers.dropContents(level, pos, prototype.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
