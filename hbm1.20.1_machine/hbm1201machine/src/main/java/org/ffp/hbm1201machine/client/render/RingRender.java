package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Flat additive ring (annulus of quads) in the local XY plane; callers rotate it as needed. */
public final class RingRender {

    private RingRender() {
    }

    public static void ring(PoseStack pose, MultiBufferSource buffers,
                            double radius, double thickness,
                            float red, float green, float blue, float alpha) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        float[] color = {red, green, blue, alpha};
        int segments = 48;
        double inner = Math.max(0.01D, radius - thickness);
        double outer = radius + thickness;
        for (int i = 0; i < segments; i++) {
            double a0 = (Math.PI * 2.0D) * i / segments;
            double a1 = (Math.PI * 2.0D) * (i + 1) / segments;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            quad(consumer, matrix, color,
                c0 * inner, s0 * inner, 0.0D,
                c0 * outer, s0 * outer, 0.0D,
                c1 * outer, s1 * outer, 0.0D,
                c1 * inner, s1 * inner, 0.0D);
            quad(consumer, matrix, color,
                c1 * inner, s1 * inner, 0.0D,
                c1 * outer, s1 * outer, 0.0D,
                c0 * outer, s0 * outer, 0.0D,
                c0 * inner, s0 * inner, 0.0D);
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, float[] color,
                             double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3) {
        vertex(consumer, matrix, color, x0, y0, z0);
        vertex(consumer, matrix, color, x1, y1, z1);
        vertex(consumer, matrix, color, x2, y2, z2);
        vertex(consumer, matrix, color, x3, y3, z3);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float[] color,
                               double x, double y, double z) {
        consumer.vertex(matrix, (float) x, (float) y, (float) z)
            .color(color[0], color[1], color[2], color[3])
            .endVertex();
    }
}
