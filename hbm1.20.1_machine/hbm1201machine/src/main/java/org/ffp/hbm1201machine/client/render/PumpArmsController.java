package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;

/** Old RenderPump Arms: coupled Y translation + Z rotation. */
public final class PumpArmsController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup("Arms");
        if (spec == null) return;
        double[] limb = PumpAnimation.limb(context);
        context.pushPose();
        try {
            context.pose().translate(0.0D, 1.0D - limb[2] + limb[0], 0.0D);
            // Old: glRotated(angDeg - 90, 0,0,-1) -> 90 - angDeg around +Z.
            PumpAnimation.rotateAround(context, spec, 90.0F - (float) limb[1]);
            context.renderGroup("Arms");
        } finally {
            context.popPose();
        }
    }
}
