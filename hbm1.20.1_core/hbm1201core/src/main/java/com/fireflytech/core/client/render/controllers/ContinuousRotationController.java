package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/** Continuous rotation around the group pivot; keeps its angle when the machine stops. */
public final class ContinuousRotationController implements TransformController {

    private final AnimationGroupSpec spec;

    public ContinuousRotationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float degrees = MachineRenderAnimationCache.continuousAngle(context.pos(), spec.group(),
            context.time(), spec.speed(), context.state().working(), spec.phase());
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pose().translate(pivot[0], pivot[1], pivot[2]);
        ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), degrees);
        context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
    }
}
