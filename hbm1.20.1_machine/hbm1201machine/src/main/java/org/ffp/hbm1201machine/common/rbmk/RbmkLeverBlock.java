package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/** Two RTTY levers: right-click top/bottom half to flip, sneak-right-click for config. */
public class RbmkLeverBlock extends RbmkInstrumentBlock {

    public RbmkLeverBlock() {
        super(RbmkColumnKind.INSTRUMENT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkLeverBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof RbmkLeverBlockEntity lever) {
                RbmkLeverBlockEntity.tick(tickLevel, pos, tickState, lever);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                if (level.getBlockEntity(pos) instanceof RbmkLeverBlockEntity lever) {
                    NetworkHooks.openScreen(serverPlayer, lever, buf -> buf.writeBlockPos(pos));
                }
            } else if (level.getBlockEntity(pos) instanceof RbmkLeverBlockEntity lever) {
                double localY = hit.getLocation().y - pos.getY();
                lever.flip(localY < 0.5D ? 1 : 0);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
