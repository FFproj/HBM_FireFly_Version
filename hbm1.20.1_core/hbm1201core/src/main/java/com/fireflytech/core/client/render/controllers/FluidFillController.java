package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;

/**
 * Scales a fluid geometry group along Y by the semantic {@code fill} value around its pivot.
 * The old HBM tank renderers do {@code translate(0, y); scale(1, fill, 1); translate(0, -y)}
 * with y=1 (liquefactor) or y=1.25 (solidifier); descriptors carry that pivot.
 */
public final class FluidFillController implements TransformController {

    private final AnimationGroupSpec spec;

    public FluidFillController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float fill = ControllerUtil.clamp01(context.state().fill());
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pose().translate(pivot[0], pivot[1], pivot[2]);
        context.pose().scale(1.0F, fill, 1.0F);
        context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
    }
}
