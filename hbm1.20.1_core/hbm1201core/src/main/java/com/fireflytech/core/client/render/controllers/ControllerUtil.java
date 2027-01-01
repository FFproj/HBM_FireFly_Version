package com.fireflytech.core.client.render.controllers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import com.fireflytech.core.api.render.AnimationGroupSpec;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import org.jetbrains.annotations.Nullable;

/** Shared axis/pivot/visibility helpers for built-in controllers. */
public final class ControllerUtil {

    private ControllerUtil() {}

    public static Direction.Axis axis(AnimationGroupSpec spec) {
        return spec.axis() != null ? spec.axis() : Direction.Axis.Y;
    }

    /**
     * Descriptor pivots/axes are in the model's canonical frame; the blockstate rotation is baked
     * into the group quads, so the pivot and axis must be rotated by the same Y angle.
     */
    public static Direction.Axis axis(AnimationContext context, AnimationGroupSpec spec) {
        Direction.Axis axis = axis(spec);
        int quarter = Math.round(-context.yRotation() / 90.0F) & 3;
        if (quarter % 2 == 0) return axis;
        return switch (axis) {
            case X -> Direction.Axis.Z;
            case Z -> Direction.Axis.X;
            case Y -> Direction.Axis.Y;
        };
    }

    /** Pivot in the baked (blockstate-rotated) frame; rotation around the block centre. */
    public static float[] pivot(AnimationContext context, AnimationGroupSpec spec) {
        float px = spec.pivotX();
        float py = spec.pivotY();
        float pz = spec.pivotZ();
        float yRotation = context.yRotation();
        if (yRotation == 0.0F) return new float[]{px, py, pz};
        double theta = Math.toRadians(-yRotation);
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        double dx = px - 0.5D;
        double dz = pz - 0.5D;
        return new float[]{
            (float) (0.5D + dx * cos + dz * sin),
            py,
            (float) (0.5D - dx * sin + dz * cos)
        };
    }

    /** Rotation only; the caller is responsible for the pivot translate/untranslate sequence. */
    public static void rotate(PoseStack pose, Direction.Axis axis, float degrees) {
        pose.mulPose(switch (axis) {
            case X -> Axis.XP.rotationDegrees(degrees);
            case Y -> Axis.YP.rotationDegrees(degrees);
            case Z -> Axis.ZP.rotationDegrees(degrees);
        });
    }

    public static void rotateAround(PoseStack pose, Direction.Axis axis, float degrees,
                                    float px, float py, float pz) {
        pose.translate(px, py, pz);
        rotate(pose, axis, degrees);
        pose.translate(-px, -py, -pz);
    }

    public static void translateAxis(PoseStack pose, Direction.Axis axis, double amount) {
        switch (axis) {
            case X -> pose.translate(amount, 0.0D, 0.0D);
            case Y -> pose.translate(0.0D, amount, 0.0D);
            case Z -> pose.translate(0.0D, 0.0D, amount);
        }
    }

    public static float clamp01(float value) {
        return Math.min(1.0F, Math.max(0.0F, value));
    }

    /**
     * Semantic predicate support. Grammar: {@code term (&& term)*}, where a term is one of
     * {@code key}, {@code !key}, {@code key==value}, {@code key!=value}. Built-in keys:
     * working, lid, progressing, has_material, electrode0..2. Unknown keys evaluate to true so
     * older descriptors keep working.
     */
    public static boolean visible(@Nullable String expression, MachineRenderState state) {
        if (expression == null || expression.isBlank()) return true;
        for (String part : expression.split("&&")) {
            if (!evaluateTerm(part.trim(), state)) return false;
        }
        return true;
    }

    private static boolean evaluateTerm(String term, MachineRenderState state) {
        if (term.isEmpty()) return true;
        int eq = term.indexOf("==");
        int neq = term.indexOf("!=");
        if (eq >= 0 || neq >= 0) {
            boolean equals = eq >= 0;
            int index = equals ? eq : neq;
            String key = term.substring(0, index).trim();
            String raw = term.substring(index + 2).trim();
            float expected;
            try {
                expected = Float.parseFloat(raw);
            } catch (NumberFormatException e) {
                return true;
            }
            float actual = scalar(key, state);
            boolean match = Math.abs(actual - expected) < 0.001F;
            return equals == match;
        }
        boolean negated = term.startsWith("!");
        String key = (negated ? term.substring(1) : term).trim();
        boolean value = switch (key) {
            case "working" -> state.working();
            case "lid" -> state.lid() > 0.5F;
            case "fill" -> state.fill() > 0.001F;
            case "progressing" -> state.scalar("progressing") > 0.5F;
            case "has_material" -> state.scalar("has_material") > 0.5F;
            case "electrode0", "electrode1", "electrode2" -> state.scalar(key) > 0.5F;
            default -> true;
        };
        return negated != value;
    }

    private static float scalar(String key, MachineRenderState state) {
        return switch (key) {
            case "working" -> state.working() ? 1.0F : 0.0F;
            case "lid" -> state.lid();
            default -> state.scalar(key);
        };
    }
}
