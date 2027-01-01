package org.ffp.hbm1201machine.client.render;

import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;
import org.jetbrains.annotations.Nullable;

/** Shared rotor angle and old RenderPump arm/piston formulas. */
final class PumpAnimation {

    private static final String SHARED_KEY = "pump_shared";

    private PumpAnimation() {}

    static float angle(AnimationContext context) {
        return MachineRenderAnimationCache.continuousAngle(context.pos(), SHARED_KEY,
            context.time(), 1.0F, context.state().working(), 0.0F);
    }

    /** @return {sin, angDegrees, cath} from the old RenderPump formulas. */
    static double[] limb(AnimationContext context) {
        double radians = Math.toRadians(angle(context));
        double sin = Math.sin(radians) * 0.5D - 0.5D;
        double cos = Math.cos(radians) * 0.5D;
        double ang = Math.acos(cos / 2.0D);
        double cath = Math.sqrt(1.0D + (cos * cos) / 2.0D);
        return new double[]{sin, Math.toDegrees(ang), cath};
    }

    static void rotateAround(AnimationContext context, @Nullable AnimationGroupSpec spec,
                             float degrees) {
        if (spec == null) return;
        float[] pivot = ControllerUtil.pivot(context, spec);
        context.pose().translate(pivot[0], pivot[1], pivot[2]);
        context.pose().mulPose(rotation(ControllerUtil.axis(context, spec), degrees));
        context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
    }

    private static Quaternionf rotation(Direction.Axis axis, float degrees) {
        return switch (axis) {
            case X -> Axis.XP.rotationDegrees(degrees);
            case Y -> Axis.YP.rotationDegrees(degrees);
            case Z -> Axis.ZP.rotationDegrees(degrees);
        };
    }
}
