package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;
import org.ffp.hbm1201machine.common.block.SixWayMachineBlock;

/**
 * Fan blades, ported from {@code RenderFan}. The six block models are pre-rotated copies of
 * {@code fan.obj} (see {@code gen_fan_6way.mjs}), so the blades arrive already in block space; this
 * controller only spins them around the fan axis (X/Y/Z depending on {@code FACING}) at the old
 * 30°/tick while the fan is powered.
 */
public final class FanBladesController implements AnimationController {

    private static final float DEGREES_PER_TICK = 30.0F;
    /** {@code continuousAngle} advances {@code 6 * speed} degrees per tick. */
    private static final float SPEED = DEGREES_PER_TICK / 6.0F;

    @Override
    public void render(AnimationContext context) {
        BlockState state = context.blockEntity().getBlockState();
        if (!state.hasProperty(SixWayMachineBlock.FACING)) return;
        Direction facing = state.getValue(SixWayMachineBlock.FACING);

        float angle = MachineRenderAnimationCache.continuousAngle(context.pos(), "Blades",
            context.time(), SPEED, context.state().working(), 0.0F);

        PoseStack pose = context.pose();
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(switch (facing.getAxis()) {
            case X -> Axis.XP.rotationDegrees(-angle);
            case Y -> Axis.YP.rotationDegrees(-angle);
            case Z -> Axis.ZP.rotationDegrees(-angle);
        });
        pose.translate(-0.5F, -0.5F, -0.5F);
        try {
            context.renderGroup("Blades");
        } finally {
            pose.popPose();
        }
    }
}
