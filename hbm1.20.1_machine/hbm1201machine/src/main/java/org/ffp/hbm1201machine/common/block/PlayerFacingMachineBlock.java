package org.ffp.hbm1201machine.common.block;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.ffp.hbm1201machine.common.init.MachineDef;

/**
 * Machine whose old HBM placement stored the player's yaw directly as the block rotation
 * (radiobox / broadcaster_pc in {@code RenderDecoBlock}). The generic machine block faces the
 * player ({@code getOpposite()}); these two blocks instead keep the canonical model aligned with
 * the direction the player was looking, reproducing the old metadata rotations exactly.
 */
public class PlayerFacingMachineBlock extends MachineBlock {

    public PlayerFacingMachineBlock(MachineDef def) {
        super(def);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(FACING, context.getHorizontalDirection());
    }
}
