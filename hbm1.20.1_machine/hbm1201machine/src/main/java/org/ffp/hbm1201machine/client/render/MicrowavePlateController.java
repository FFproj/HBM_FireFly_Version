package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Old {@code RenderMicrowave}: while the process timer runs, {@code plate_Cylinder} spins around
 * the block's Y axis at a rate proportional to the speed setting; when the timer reaches zero the
 * plate keeps its current angle. The descriptor supplies the pivot/axis, this controller supplies
 * the per-speed angle (the built-in continuous controller uses a fixed speed).
 */
public final class MicrowavePlateController implements AnimationController {

    private static final String GROUP = "plate_Cylinder";

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(GROUP);
        if (spec == null) return;

        float speed = Math.max(0, context.state().speed());
        float degrees = MachineRenderAnimationCache.continuousAngle(context.pos(), spec.group(),
            context.time(), speed, context.state().working(), spec.phase());
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pushPose();
        try {
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), degrees);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.renderGroup(GROUP);
        } finally {
            context.popPose();
        }
    }
}
