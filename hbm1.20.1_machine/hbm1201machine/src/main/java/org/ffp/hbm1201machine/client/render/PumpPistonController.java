package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;

/** Old RenderPump Piston: coupled Y translation only. */
public final class PumpPistonController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        double[] limb = PumpAnimation.limb(context);
        context.pushPose();
        try {
            context.pose().translate(0.0D, 1.0D - limb[2] + limb[0], 0.0D);
            context.renderGroup("Piston");
        } finally {
            context.popPose();
        }
    }
}
