package com.fireflytech.core.client.render.controllers;

import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.TransformController;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

/**
 * Lid-driven translation along the axis: {@code distance * lid}, with the lid value smoothed on
 * the client. The old arc furnace moves its lid, electrode rings and electrodes on the same
 * vertical lift, so each of those groups uses its own LID entry with the same distance.
 *
 * <p>{@code speed} scales the smoothing rate (default 1 = one lid unit per 60 ticks, matching the
 * old {@code 60F / (upgrade * 0.5 + 1)} base).
 */
public final class LidTranslationController implements TransformController {

    private static final float BASE_RATE = 1.0F / 60.0F;

    private final AnimationGroupSpec spec;

    public LidTranslationController(AnimationGroupSpec spec) {
        this.spec = spec;
    }

    @Override
    public String group() {
        return spec.group();
    }

    @Override
    public void applyTransform(AnimationContext context) {
        float multiplier = spec.speed() > 0.0F ? spec.speed() : 1.0F;
        // Semantic speed is a "level": old arc furnace uses 60 / (level * 0.5 + 1) ticks per lid.
        float level = Math.max(0, context.state().speed());
        multiplier *= 1.0F + level * 0.5F;
        float lid = MachineRenderAnimationCache.doorLid(context.pos(), spec.group(), context.time(),
            ControllerUtil.clamp01(context.state().lid()), BASE_RATE * multiplier);
        ControllerUtil.translateAxis(context.pose(), ControllerUtil.axis(context, spec),
            spec.distance() * lid);
    }
}
