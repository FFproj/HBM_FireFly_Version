package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Old RenderHeatingOven Door is a Z translation (doorAngle * 0.75 / 135), not a rotation.
 * Descriptor: mode CUSTOM, axis Z, distance 0.75; lid 0..1 drives the translation.
 */
public final class OvenDoorController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup("Door");
        if (spec == null) return;
        // The oven door is a horizontal sliding panel; 0.06 gives roughly 17 ticks per stroke.
        float lid = MachineRenderAnimationCache.doorLid(context.pos(), spec.group(),
            context.time(), ControllerUtil.clamp01(context.state().lid()), 0.06F);
        context.pushPose();
        try {
            ControllerUtil.translateAxis(context.pose(), ControllerUtil.axis(context, spec),
                spec.distance() * lid);
            context.renderGroup("Door");
        } finally {
            context.popPose();
        }
    }
}
