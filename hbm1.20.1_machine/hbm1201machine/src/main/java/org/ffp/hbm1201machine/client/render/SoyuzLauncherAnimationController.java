package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Old {@code RenderSoyuzLauncher}/{@code SoyuzLauncherPronter}: the tower and support arms open
 * by 45 degrees around X. Old pivots {@code (0,5.5,5.5)} / {@code (0,5.5,-6.5)} become
 * {@code (0.5,1.5,6.0)} / {@code (0.5,1.5,-6.0)} after the merged model bakes the
 * {@code (+0.5,-4,+0.5)} offset. The tower rotates {@code +rot}, the support {@code -rot};
 * {@code rot} is 45 when no rocket is loaded, 0 when one is loaded, and ramps 0..45 over the
 * last 20 ticks of the countdown (see {@code SoyuzLauncherBehavior.renderLid()}).
 */
public final class SoyuzLauncherAnimationController implements AnimationController {

    private static final float OPEN_DEGREES = 45.0F;

    private final String group;
    private final float direction;

    public SoyuzLauncherAnimationController(String group, float direction) {
        this.group = group;
        this.direction = direction;
    }

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(group);
        if (spec == null) return;

        float lid = MachineRenderAnimationCache.doorLid(context.pos(), group, context.time(),
            ControllerUtil.clamp01(context.state().lid()));
        float[] pivot = ControllerUtil.pivot(context, spec);

        context.pushPose();
        try {
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec),
                OPEN_DEGREES * lid * direction);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.renderGroup(group);
        } finally {
            context.popPose();
        }
    }
}
