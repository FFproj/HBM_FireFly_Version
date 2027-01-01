package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;

/**
 * Old {@code RenderIndustrialTurbine}: the gauge needle rotates around Z by
 * {@code 135 - (steamTypeId - GAS_ID) * 90}. The port only supports regular steam, so the needle
 * stays at a fixed 135 degrees.
 */
public final class IndustrialTurbineGaugeController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup("Gauge");
        if (spec == null) return;
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pushPose();
        try {
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), 135.0F);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.renderGroup("Gauge");
        } finally {
            context.popPose();
        }
    }
}
