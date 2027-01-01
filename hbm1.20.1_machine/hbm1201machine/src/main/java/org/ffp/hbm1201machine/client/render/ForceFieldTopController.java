package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;

/**
 * Old {@code RenderMachineForceField}: the top ring spins at
 * {@code System.currentTimeMillis() / 10) % 360} — 100 degrees per second, i.e. 5 degrees per tick
 * — while the field is active; otherwise it is drawn unrotated.
 */
public final class ForceFieldTopController implements AnimationController {

    private static final String GROUP = "Top";

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(GROUP);
        if (spec == null) return;
        float degrees = context.state().working()
            ? (float) ((context.time() * 5.0D) % 360.0D) : 0.0F;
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
