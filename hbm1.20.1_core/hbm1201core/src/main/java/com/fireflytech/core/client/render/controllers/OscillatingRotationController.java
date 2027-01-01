package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Sinusoidal rotation around the group pivot (swinging cables, radar dishes). {@code distance} is
 * the amplitude in degrees, {@code speed} the angular speed in radians per tick, {@code phase} an
 * additive phase in degrees. Freezes at the current angle when the machine stops working.
 */
public final class OscillatingRotationController implements TransformController {

    private final AnimationGroupSpec spec;

    public OscillatingRotationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        // Old arc furnace cables only apply the sine transform while progressing; when idle they
        // render at rest. Do not freeze at a non-zero angle after the machine stops.
        if (!context.state().working()) return;
        float phase = MachineRenderAnimationCache.oscillationPhase(context.pos(), spec.group(),
            context.time(), spec.speed(), true, spec.phase());
        float degrees = spec.distance() * (float) Math.sin(phase);
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pose().translate(pivot[0], pivot[1], pivot[2]);
        ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), degrees);
        context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
    }
}
