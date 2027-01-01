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

/** Four RTTY keys: right-click a quadrant to press, sneak-right-click for config. */
public class RbmkKeypadBlock extends RbmkInstrumentBlock {

    public RbmkKeypadBlock() {
        super(RbmkColumnKind.INSTRUMENT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkKeypadBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof RbmkKeypadBlockEntity keypad) {
                RbmkKeypadBlockEntity.tick(tickLevel, pos, tickState, keypad);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                if (level.getBlockEntity(pos) instanceof RbmkKeypadBlockEntity keypad) {
                    NetworkHooks.openScreen(serverPlayer, keypad, buf -> buf.writeBlockPos(pos));
                }
            } else if (level.getBlockEntity(pos) instanceof RbmkKeypadBlockEntity keypad) {
                double localX = hit.getLocation().x - pos.getX();
                double localY = hit.getLocation().y - pos.getY();
                int index = (localY < 0.5D ? 2 : 0) + (localX < 0.5D ? 1 : 0);
                keypad.press(index);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
