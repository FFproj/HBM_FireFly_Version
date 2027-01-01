package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;

/**
 * Straight, double-sided laser beam using the vanilla lightning render type (position + colour,
 * additive). The old beam had spiral ribbons; this keeps the same colours and length without an
 * extra texture.
 */
public final class BeamRender {

    private BeamRender() {
    }

    public static void draw(PoseStack pose, MultiBufferSource buffers, Direction direction,
                            double length, double radius,
                            float red, float green, float blue, float alpha) {
        if (length <= 0.0D) return;
        double dx = direction.getStepX();
        double dy = direction.getStepY();
        double dz = direction.getStepZ();
        double sx = 0.5D + dx * 0.5D;
        double sy = 0.5D + dy * 0.5D;
        double sz = 0.5D + dz * 0.5D;
        double ex = sx + dx * length;
        double ey = sy + dy * length;
        double ez = sz + dz * length;

        // Horizontal side vector and vertical up vector, both perpendicular to the beam.
        double sideX = -dz;
        double sideY = 0.0D;
        double sideZ = dx;
        double sideLength = Math.sqrt(sideX * sideX + sideZ * sideZ);
        if (sideLength < 1.0E-4D) {
            sideX = 1.0D;
            sideY = 0.0D;
            sideZ = 0.0D;
            sideLength = 1.0D;
        }
        sideX /= sideLength;
        sideZ /= sideLength;
        double upX = sideY * dz - sideZ * dy;
        double upY = sideZ * dx - sideX * dz;
        double upZ = sideX * dy - sideY * dx;

        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        float[] color = {red, green, blue, alpha};

        ribbon(consumer, matrix, color,
            sx, sy, sz, ex, ey, ez,
            sideX * radius, sideY * radius, sideZ * radius);
        ribbon(consumer, matrix, color,
            sx, sy, sz, ex, ey, ez,
            upX * radius, upY * radius, upZ * radius);
    }

    private static void ribbon(VertexConsumer consumer, Matrix4f matrix, float[] color,
                               double sx, double sy, double sz,
                               double ex, double ey, double ez,
                               double ox, double oy, double oz) {
        quad(consumer, matrix, color,
            sx - ox, sy - oy, sz - oz,
            sx + ox, sy + oy, sz + oz,
            ex + ox, ey + oy, ez + oz,
            ex - ox, ey - oy, ez - oz);
        quad(consumer, matrix, color,
            ex - ox, ey - oy, ez - oz,
            ex + ox, ey + oy, ez + oz,
            sx + ox, sy + oy, sz + oz,
            sx - ox, sy - oy, sz - oz);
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
