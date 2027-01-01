package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/**
 * Additive centre glow made of three double-sided axis quads (XZ / XY / YZ), so it is visible
 * from every angle without a texture. Used by the DFC core/receiver and the ICF core.
 */
public final class GlowRender {

    private GlowRender() {
    }

    public static void glow(PoseStack pose, MultiBufferSource buffers,
                            double x, double y, double z, double size,
                            float red, float green, float blue, float alpha) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        float[] color = {red, green, blue, alpha};
        quad(consumer, matrix, color, x - size, y, z - size, x + size, y, z - size,
            x + size, y, z + size, x - size, y, z + size);
        quad(consumer, matrix, color, x - size, y - size, z, x + size, y - size, z,
            x + size, y + size, z, x - size, y + size, z);
        quad(consumer, matrix, color, x, y - size, z - size, x, y - size, z + size,
            x, y + size, z + size, x, y + size, z - size);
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
        vertex(consumer, matrix, color, x3, y3, z3);
        vertex(consumer, matrix, color, x2, y2, z2);
        vertex(consumer, matrix, color, x1, y1, z1);
        vertex(consumer, matrix, color, x0, y0, z0);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float[] color,
                               double x, double y, double z) {
        consumer.vertex(matrix, (float) x, (float) y, (float) z)
            .color(color[0], color[1], color[2], color[3])
            .endVertex();
    }
}
