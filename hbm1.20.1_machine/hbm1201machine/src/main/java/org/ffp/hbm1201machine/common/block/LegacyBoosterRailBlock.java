package org.ffp.hbm1201machine.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Old {@code RailBooster}: max speed 1.0, inflexible, and every minecart pass multiplies its
 * motion by 1.15 (old {@code onMinecartPass}). Forge calls
 * {@code IForgeBaseRailBlock.onMinecartPass} each tick while a cart is on the rail, which is the
 * modern equivalent of the 1.7 hook.
 */
public final class LegacyBoosterRailBlock extends LegacyRailBlock {

    /** Old {@code cart.motionX/Y/Z *= 1.15F}. */
    private static final double BOOST = 1.15D;

    public LegacyBoosterRailBlock(BlockBehaviour.Properties properties) {
        super(properties, 1.0F, false);
    }

    @Override
    public void onMinecartPass(BlockState state, Level level, BlockPos pos,
                               AbstractMinecart cart) {
        Vec3 motion = cart.getDeltaMovement();
        cart.setDeltaMovement(motion.x * BOOST, motion.y * BOOST, motion.z * BOOST);
    }
}
