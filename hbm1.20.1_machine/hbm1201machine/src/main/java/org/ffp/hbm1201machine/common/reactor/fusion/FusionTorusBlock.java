package org.ffp.hbm1201machine.common.reactor.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * One id for the fusion torus: {@code shell=false} is the controller placed by
 * {@code struct_torus_core}; {@code shell=true} cells are the formed shell and keep the component
 * skin of the block the player built there.
 */
public class FusionTorusBlock extends BaseEntityBlock {

    public static final BooleanProperty SHELL = BooleanProperty.create("shell");
    public static final EnumProperty<FusionComponentBlock.Variant> VARIANT =
        EnumProperty.create("variant", FusionComponentBlock.Variant.class);

    public FusionTorusBlock() {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 60.0F)
            .pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(SHELL, false)
            .setValue(VARIANT, FusionComponentBlock.Variant.BASE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHELL, VARIANT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(SHELL)) return new FusionShellBlockEntity(pos, state);
        return new FusionTorusBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        if (state.getValue(SHELL)) {
            return (tickLevel, pos, tickState, be) -> {
                if (be instanceof FusionShellBlockEntity shell) shell.serverTick();
            };
        }
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof FusionTorusBlockEntity torus) torus.serverTick();
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(SHELL)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        if (!(level.getBlockEntity(pos) instanceof FusionTorusBlockEntity torus)) {
            return InteractionResult.PASS;
        }
        if (!torus.formed()) {
            player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Fusion torus is not formed"), false);
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, torus, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof FusionTorusBlockEntity torus) {
                torus.deform();
            } else if (level.getBlockEntity(pos) instanceof FusionShellBlockEntity shell) {
                FusionTorusBlockEntity torus = shell.controller();
                if (torus != null) torus.deform();
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
