package org.ffp.hbm1201machine.client.render;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import com.fireflytech.core.client.render.controllers.ControllerUtil;
import com.fireflytech.core.client.render.state.MachineRenderAnimationCache;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Old {@code RenderExcavator}: the two crusher wheels turn in opposite directions; the drill bit
 * spins around Y while the shaft telescopes down by the old {@code drillExtension}. The extension
 * is interpolated client-side toward {@code targetDepth} (aux[0]).
 *
 * <p>Old rates: drill/crusher 15 deg/tick ({@code continuousAngle} uses 6*speed, so the behaviour
 * sends speed=5 and this controller divides by 2). Crusher wheels only spin in crusher mode
 * (aux[1]); the drill spins whenever the machine is operational.
 */
public final class ExcavatorAnimationController implements AnimationController {

    private static final String DRILL_CLOCK = "excavator_drill";
    private static final String CRUSHER_CLOCK = "excavator_crusher";

    private static final class ExtState {
        float value;
        double lastTime;

        ExtState(float value, double lastTime) {
            this.value = value;
            this.lastTime = lastTime;
        }
    }

    /** Old client-side drillExtension interpolation, one entry per machine. */
    private static final Map<BlockPos, ExtState> EXTENSIONS = new ConcurrentHashMap<>();

    private final String group;

    public ExcavatorAnimationController(String group) {
        this.group = group;
    }

    @Override
    public void render(AnimationContext context) {
        AnimationGroupSpec spec = context.descriptor() == null
            ? null : context.descriptor().animatedGroup(group);
        if (spec == null) return;

        MachineRenderState state = context.state();
        float speed = state.speed() / 2.0F;
        float[] pivot = ControllerUtil.pivot(context, spec);

        if (group.startsWith("Crusher")) {
            float angle = MachineRenderAnimationCache.continuousAngle(context.pos(), CRUSHER_CLOCK,
                context.time(), speed, state.working() && state.aux(1) != 0, 0.0F);
            float direction = "Crusher1".equals(group) ? -1.0F : 1.0F;
            context.pushPose();
            try {
                context.pose().translate(pivot[0], pivot[1], pivot[2]);
                ControllerUtil.rotate(context.pose(), ControllerUtil.axis(context, spec),
                    angle * direction);
                context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
                context.renderGroup(group);
            } finally {
                context.popPose();
            }
            return;
        }

        float rotation = MachineRenderAnimationCache.continuousAngle(context.pos(), DRILL_CLOCK,
            context.time(), speed, state.working(), 0.0F);
        float extension = extension(context, state.aux(0));

        context.pushPose();
        try {
            // Old renderer: rotate around Y by -drillRotation, then translate down by the
            // extension. The Y translation is unaffected by the rotation.
            context.pose().translate(pivot[0], pivot[1], pivot[2]);
            ControllerUtil.rotate(context.pose(), Direction.Axis.Y, -rotation);
            context.pose().translate(-pivot[0], -pivot[1], -pivot[2]);
            context.pose().translate(0.0D, -extension, 0.0D);

            if ("Drillbit".equals(group)) {
                context.renderGroup(group);
            } else {
                // Old while(ext >= -1.5) loop: one 2-block shaft segment per step, stacked upward.
                int segments = shaftSegments(extension);
                for (int i = 0; i < segments; i++) {
                    context.renderGroup(group);
                    context.pose().translate(0.0D, 2.0D, 0.0D);
                }
            }
        } finally {
            context.popPose();
        }
    }

    /** Old client code: max(0.15, |diff|/10) blocks per tick toward targetDepth. */
    private static float extension(AnimationContext context, int target) {
        ExtState state = EXTENSIONS.computeIfAbsent(context.pos(),
            pos -> new ExtState(target, context.time()));
        double delta = Math.max(0.0D, context.time() - state.lastTime);
        state.lastTime = context.time();
        float diff = target - state.value;
        float step = Math.max(0.15F, Math.abs(diff) / 10.0F) * (float) delta;
        if (Math.abs(diff) <= step) {
            state.value = target;
        } else {
            state.value += Math.signum(diff) * step;
        }
        return state.value;
    }

    /** Number of shaft segments the old {@code while(ext >= -1.5)} loop would draw. */
    private static int shaftSegments(float extension) {
        return Math.max(0, (int) Math.floor((extension + 1.5D) / 2.0D) + 1);
    }
}
