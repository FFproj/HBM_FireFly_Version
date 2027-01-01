package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;

/** Translation along the axis driven by progress/duration. */
public final class ProgressTranslationController implements TransformController {

    private final AnimationGroupSpec spec;

    public ProgressTranslationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float t = context.state().duration() > 0
            ? ControllerUtil.clamp01((context.state().progress() + context.partialTick())
                / (float) context.state().duration())
            : 0.0F;
        ControllerUtil.translateAxis(context.pose(), ControllerUtil.axis(context, spec),
            spec.distance() * t);
    }
}
