package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code rbmk_steam_inlet} / {@code rbmk_steam_outlet}: a side block that feeds water into,
 * or drains superheated steam from, the four adjacent RBMK columns while the ReaSim boiler dial
 * is enabled.
 */
public class RbmkSteamPortBlock extends BaseEntityBlock {

    private final boolean inlet;

    public RbmkSteamPortBlock(boolean inlet) {
        super(Properties.of()
            .mapColor(MapColor.METAL)
            .strength(5.0F, 10.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
        this.inlet = inlet;
    }

    public boolean inlet() {
        return inlet;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkSteamPortBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof RbmkSteamPortBlockEntity port) {
                RbmkSteamPortBlockEntity.tick(port);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkSteamPortBlockEntity port) {
            serverPlayer.displayClientMessage(Component.literal(
                (inlet ? "RBMK steam inlet" : "RBMK steam outlet")
                    + "  " + port.tank().getFluidStack().getAmount() + " / "
                    + port.tank().getCapacity() + " mB"), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
