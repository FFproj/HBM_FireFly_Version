package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Tiny procedural cube used for the machine-body animations (bench clamps, tower beacon).
 * Vertices are emitted in the entity QUADS format the other BERs already use.
 */
public final class SimpleBoxRenderer {

    private SimpleBoxRenderer() {
    }

    /** Draws an axis-aligned box centred on the current pose origin. */
    public static void box(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture,
                           int light, int overlay, float red, float green, float blue,
                           float half) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        Matrix4f m = pose.last().pose();
        float s = half;
        // -Z / +Z
        face(vc, m, -s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s, 0, 0, 1,
            red * 0.8F, green * 0.8F, blue * 0.8F, overlay, light);
        face(vc, m, s, -s, s, -s, -s, s, -s, s, s, s, s, s, 0, 0, -1,
            red * 0.8F, green * 0.8F, blue * 0.8F, overlay, light);
        // -X / +X
        face(vc, m, -s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s, -1, 0, 0,
            red * 0.6F, green * 0.6F, blue * 0.6F, overlay, light);
        face(vc, m, s, -s, -s, s, -s, s, s, s, s, s, s, -s, 1, 0, 0,
            red * 0.6F, green * 0.6F, blue * 0.6F, overlay, light);
        // -Y / +Y
        face(vc, m, -s, -s, s, s, -s, s, s, -s, -s, -s, -s, -s, 0, -1, 0,
            red * 0.5F, green * 0.5F, blue * 0.5F, overlay, light);
        face(vc, m, -s, s, -s, s, s, -s, s, s, s, -s, s, s, 0, 1, 0,
            red, green, blue, overlay, light);
    }

    private static void face(VertexConsumer vc, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float nx, float ny, float nz,
                             float r, float g, float b, int overlay, int light) {
        vc.vertex(m, x1, y1, z1).color(r, g, b, 1.0F).uv(0, 1)
            .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 1.0F).uv(1, 1)
            .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 1.0F).uv(1, 0)
            .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(r, g, b, 1.0F).uv(0, 0)
            .overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
    }
}
