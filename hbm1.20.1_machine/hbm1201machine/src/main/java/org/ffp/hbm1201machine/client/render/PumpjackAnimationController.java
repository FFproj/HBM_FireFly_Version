package org.ffp.hbm1201machine.client.render;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Old {@code RenderPumpjack}: the rotor turns around its axle; the head rocks by
 * {@code sin(rotor) * 0.25} degrees (old {@code Math.toDegrees(sin) * 0.25}) and the carriage
 * follows {@code -sin(rotor)} vertically. The same rotor angle is shared by all three groups
 * through the animation cache key {@code "Rotor"}.
 *
 * <p>The 1.20 port rotated the old model 90 degrees (old Z axis -&gt; new X), so the old X-axis
 * rotations become Z-axis rotations. {@code renderSpeed()} is in old degrees per tick; the cache
 * multiplies its input by 6, hence the {@code /6}.
 */
public final class PumpjackAnimationController implements AnimationController {

    private static final String ROTOR_KEY = "Rotor";

    private final String group;

    public PumpjackAnimationController(String group) {
        this.group = group;
    }

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(group);
        if (spec == null) return;

        float speed = context.state().speed() / 6.0F;
        float rotor = MachineRenderAnimationCache.continuousAngle(context.pos(), ROTOR_KEY,
            context.time(), speed, context.state().working(), 0.0F);
        float[] pivot = ControllerUtil.pivot(context, spec);

        context.pushPose();
        try {
            switch (group) {
                case "Rotor" -> {
                    context.pose().translate(pivot[0], pivot[1], pivot[2]);
                    ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec),
                        rotor - 90.0F);
                    context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
                }
                case "Head" -> {
                    float degrees = (float) (Math.toDegrees(Math.sin(Math.toRadians(rotor))) * 0.25D);
                    context.pose().translate(pivot[0], pivot[1], pivot[2]);
                    ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec), degrees);
                    context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
                }
                case "Carriage" -> context.pose().translate(0.0, -Math.sin(Math.toRadians(rotor)), 0.0);
                default -> {
                }
            }
            context.renderGroup(group);
        } finally {
            context.popPose();
        }
    }
}
