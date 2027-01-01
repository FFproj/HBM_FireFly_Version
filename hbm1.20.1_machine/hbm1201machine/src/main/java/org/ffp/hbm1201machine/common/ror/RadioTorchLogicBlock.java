package org.ffp.hbm1201machine.common.ror;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.ffp.hbm1201machine.common.init.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

/** Old {@code RadioTorchLogic}: RTTY comparison table to redstone. */
public class RadioTorchLogicBlock extends RadioTorchSignalBlock {

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioTorchLogicBlockEntity(pos, state);
    }

    @Override
    protected boolean isValidSupport(BlockEntity support) {
        return support != null;
    }

    @Override
    protected boolean isValidSupport(BlockGetter level, BlockPos supportPos) {
        return !level.getBlockState(supportPos).isAir();
    }

    @Override
    protected int signal(@Nullable BlockEntity be) {
        return be instanceof RadioTorchLogicBlockEntity logic ? logic.lastState() : 0;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.RADIO_TORCH_LOGIC.get(),
            RadioTorchLogicBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof RadioTorchLogicBlockEntity logic) {
            NetworkHooks.openScreen(serverPlayer, logic, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
