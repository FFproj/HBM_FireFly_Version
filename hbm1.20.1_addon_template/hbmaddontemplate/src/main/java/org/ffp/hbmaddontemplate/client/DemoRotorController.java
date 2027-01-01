package org.ffp.hbmaddontemplate.client;

import com.mojang.math.Axis;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;

/**
 * Content-provided animation. The descriptor references this controller by id
 * ({@code hbmaddontemplate:demo_rotor}) with {@code "mode": "custom"}; the core BER owns the
 * pipeline and this class only applies a transform and draws its group.
 */
public final class DemoRotorController implements AnimationController {

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec rotor = context.descriptor() == null
            ? null : context.descriptor().animatedGroup("Rotor");
        if (rotor == null) return;

        // Continuous motion is client-side: integrate game time while the server says the machine
        // is working (renderSpeed 1). No per-tick angle packets.
        float speed = context.state().scalar("speed");
        float degrees = speed <= 0.0F ? 0.0F
            : (float) ((context.time() * 6.0D * speed) % 360.0D);

        context.pushPivot(rotor.pivotX(), rotor.pivotY(), rotor.pivotZ());
        context.pose().mulPose(Axis.YP.rotationDegrees(degrees));
        context.pose().translate(-rotor.pivotX(), -rotor.pivotY(), -rotor.pivotZ());
        context.renderGroup("Rotor");
        context.popPose();
    }
}
