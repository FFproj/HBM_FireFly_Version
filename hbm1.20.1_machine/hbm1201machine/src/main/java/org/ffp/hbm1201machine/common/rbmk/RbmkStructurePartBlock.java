package org.ffp.hbm1201machine.common.rbmk;

import com.fireflytech.core.common.block.MachinePartBlock;
import com.fireflytech.core.common.blockentity.MachinePartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible structure cell of the old RBMK console / crane console dummyable volumes. The master
 * block's block entity renderer draws the whole model, so these cells must not render anything;
 * they only supply collision and forward right-clicks to the master GUI.
 */
public class RbmkStructurePartBlock extends MachinePartBlock {

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RbmkStructurePartBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof MachinePartBlockEntity part) {
            BlockPos master = part.getMasterPos();
            if (master != null && level.getBlockEntity(master) instanceof MenuProvider provider) {
                NetworkHooks.openScreen(serverPlayer, provider, buf -> buf.writeBlockPos(master));
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
