package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/** Door/lid rotation around the pivot, smoothed toward the last received lid value. */
public final class DoorRotationController implements TransformController {

    private final AnimationGroupSpec spec;

    public DoorRotationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float lid = MachineRenderAnimationCache.doorLid(context.pos(), spec.group(), context.time(),
            ControllerUtil.clamp01(context.state().lid()));
        // Use speed as the hinge direction: 1 = one way, -1 = the other way. Doors default to 1.
        float direction = spec.speed() == 0.0F ? 1.0F : spec.speed();
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pose().translate(pivot[0], pivot[1], pivot[2]);
        ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec),
            -90.0F * lid * direction);
        context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
    }
}
