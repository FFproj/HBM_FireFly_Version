package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.api.rbmk.RbmkColumnKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** RBMK heat exchanger (old {@code rbmk_heater}): coolant in, hot coolant out. */
public class RbmkHeaterBlock extends RbmkColumnBlock {

    public RbmkHeaterBlock() {
        super(RbmkColumnKind.HEAT_EXCHANGER);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkHeaterBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (tryToggleLid(level, pos, player, hand)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RbmkHeaterBlockEntity heater) {
            NetworkHooks.openScreen(serverPlayer, heater, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
