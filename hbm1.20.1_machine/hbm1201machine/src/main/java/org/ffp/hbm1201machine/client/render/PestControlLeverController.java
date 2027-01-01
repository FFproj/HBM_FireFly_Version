package org.ffp.hbm1201machine.client.render;

import net.minecraft.core.Direction;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;

/**
 * Old {@code ModelRadio.renderModel(scale, rotation)}: the lever's {@code rotateAngleX} is
 * {@code -(rotation / 180 * PI)} with rotation 20 (off) or 160 (on). The old renderer's 180° Z
 * flip negates that X rotation, so the baked OBJ needs +20° / +160° around the lever pivot.
 * The discrete state comes from {@code working} (the {@code active} blockstate).
 */
public final class PestControlLeverController implements AnimationController {

    private static final String GROUP = "Lever";
    private static final float OFF_DEGREES = 20.0F;
    private static final float ON_DEGREES = 160.0F;

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(GROUP);
        if (spec == null) return;
        float degrees = context.state().working() ? ON_DEGREES : OFF_DEGREES;
        float[] pivot = ControllerUtil.pivot(context, spec);
        Direction.Axis axis = ControllerUtil.axis(context, spec);
        context.pushPose();
        try {
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), axis, degrees);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.renderGroup(GROUP);
        } finally {
            context.popPose();
        }
    }
}
