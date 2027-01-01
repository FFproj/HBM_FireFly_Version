package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;

/** Old RenderPump Rotor: Z rotation by (rot - 90). */
public final class PumpRotorController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup("Rotor");
        if (spec == null) return;
        context.pushPose();
        try {
            PumpAnimation.rotateAround(context, spec, PumpAnimation.angle(context) - 90.0F);
            context.renderGroup("Rotor");
        } finally {
            context.popPose();
        }
    }
}
