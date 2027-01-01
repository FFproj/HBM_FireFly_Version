package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.MachineOverlayRenderer;
import org.ffp.hbm1201machine.common.blockentity.MachineBlockEntity;
import org.ffp.hbm1201machine.common.machine.behavior.ForceFieldBehavior;
import org.joml.Matrix4f;

/**
 * Old {@code RenderMachineForceField.generateSphere}: a latitude/longitude line sphere centred on
 * the block, radius = {@link ForceFieldBehavior#radius()}, colour green/red from the synced
 * behaviour (red while blinking). Drawn with {@link RenderType#lines()} (no texture/lighting),
 * exactly like the old GL_LINES pass.
 */
public final class ForceFieldOverlayRenderer implements MachineOverlayRenderer {

    @Override
    public void render(AnimationContext context) {
        BlockEntity be = context.blockEntity();
        if (!(be instanceof MachineBlockEntity machine)
            || !(machine.behavior() instanceof ForceFieldBehavior field)) return;
        if (!field.renderWorking()) return;

        float radius = field.radius();
        int color = field.color();
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        int lat = (int) (16 + radius * 0.125F);
        int lon = lat * 2;
        PoseStack pose = context.pose();
        pose.pushPose();
        try {
            pose.translate(0.5D, 0.5D, 0.5D);
            Matrix4f matrix = pose.last().pose();
            VertexConsumer vc = context.buffers().getBuffer(RenderType.lines());

            // Latitude rings.
            for (int i = 1; i < lat; i++) {
                double phi = Math.PI * i / lat;
                double y = Math.cos(phi) * radius;
                double ring = Math.sin(phi) * radius;
                for (int k = 0; k < lon; k++) {
                    double a0 = 2.0D * Math.PI * k / lon;
                    double a1 = 2.0D * Math.PI * (k + 1) / lon;
                    line(vc, matrix, Math.cos(a0) * ring, y, Math.sin(a0) * ring,
                        Math.cos(a1) * ring, y, Math.sin(a1) * ring, r, g, b);
                }
            }
            // Longitude meridians.
            for (int k = 0; k < lon; k++) {
                double a = 2.0D * Math.PI * k / lon;
                double cx = Math.cos(a);
                double cz = Math.sin(a);
                for (int i = 0; i < lat; i++) {
                    double p0 = Math.PI * i / lat;
                    double p1 = Math.PI * (i + 1) / lat;
                    double y0 = Math.cos(p0) * radius;
                    double r0 = Math.sin(p0) * radius;
                    double y1 = Math.cos(p1) * radius;
                    double r1 = Math.sin(p1) * radius;
                    line(vc, matrix, cx * r0, y0, cz * r0, cx * r1, y1, cz * r1, r, g, b);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static void line(VertexConsumer vc, Matrix4f matrix,
                             double x0, double y0, double z0,
                             double x1, double y1, double z1,
                             int r, int g, int b) {
        vc.vertex(matrix, (float) x0, (float) y0, (float) z0)
            .color(r, g, b, 255).normal(0.0F, 1.0F, 0.0F).endVertex();
        vc.vertex(matrix, (float) x1, (float) y1, (float) z1)
            .color(r, g, b, 255).normal(0.0F, 1.0F, 0.0F).endVertex();
    }
}
