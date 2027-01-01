package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/** Sinusoidal translation along the axis (piston/oscillating arm). */
public final class OscillateTranslationController implements TransformController {

    private final AnimationGroupSpec spec;

    public OscillateTranslationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float phase = MachineRenderAnimationCache.oscillationPhase(context.pos(), spec.group(),
            context.time(), spec.speed(), context.state().working(), spec.phase());
        ControllerUtil.translateAxis(context.pose(), ControllerUtil.axis(context, spec),
            spec.distance() * Math.sin(phase) + spec.offset());
    }
}
