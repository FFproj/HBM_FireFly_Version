package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Old {@code RenderSawmill}: the blade spins at twice the gear speed and in the opposite
 * direction; the two gears turn in opposite directions. Speed comes from the behaviour's
 * heat-proportional {@code renderSpeed()} (the built-in continuous controller uses a fixed speed).
 *
 * <p>One instance per group (the registry factory is invoked once per animated group). The blade
 * is hidden entirely while the sawmill has no blade ({@code aux[0] == 0}).
 */
public final class SawmillSpinController implements AnimationController {

    private final String group;
    private final float direction;

    public SawmillSpinController(String group, float direction) {
        this.group = group;
        this.direction = direction;
    }

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(group);
        if (spec == null) return;
        if ("Blade".equals(group) && context.state().aux(0) == 0) return;

        float speed = Math.max(0, context.state().speed()) * direction;
        float degrees = MachineRenderAnimationCache.continuousAngle(context.pos(), group,
            context.time(), speed, context.state().working(), spec.phase());
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pushPose();
        try {
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), degrees);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.renderGroup(group);
        } finally {
            context.popPose();
        }
    }
}
