package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.ffp.hbm1201machine.common.blockentity.TurretMaxwellBlockEntity;
import org.joml.Matrix4f;

/**
 * Old {@code RenderTurretMaxwell}: Chekhov base, Howard carriage and the microwave emitter. While
 * the turret is firing a simplified translucent blue beam runs from the muzzle to the target
 * (the old renderer drew eight spirals with {@code BeamPronter}).
 */
public class TurretMaxwellRenderer implements BlockEntityRenderer<TurretMaxwellBlockEntity> {

    private static final ResourceLocation FRAME = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_chekhov.obj");
    private static final ResourceLocation HOWARD = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_howard.obj");
    private static final ResourceLocation MICROWAVE = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_microwave.obj");
    private static final ResourceLocation BASE = tex("base");
    private static final ResourceLocation CARRIAGE = tex("carriage_ciws");
    private static final ResourceLocation BODY = tex("maxwell");
    private static final float PIVOT_Y = 1.5F;

    /**
     * Old beam GL state: additive blending, no depth writes, no culling.
     */
    private static final RenderType BEAM = RenderType.create("hbm_maxwell_beam",
        DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 131072, false, false,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                GameRenderer::getPositionColorShader))
            .setTransparencyState(new RenderStateShard.TransparencyStateShard("hbm_additive",
                () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE);
                },
                () -> {
                    RenderSystem.disableBlend();
                    RenderSystem.defaultBlendFunc();
                }))
            .setCullState(new RenderStateShard.CullStateShard(false))
            .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
            .createCompositeState(false));

    public TurretMaxwellRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    @Override
    public void render(TurretMaxwellBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj frame = PanelObj.get(FRAME);
        PanelObj howard = PanelObj.get(HOWARD);
        PanelObj microwave = PanelObj.get(MICROWAVE);
        if (frame.isEmpty() || howard.isEmpty() || microwave.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);

        pose.pushPose();
        pose.translate(1.0D, 0.0D, 1.0D);
        renderGroup(frame, "Base", BASE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        renderGroup(howard, "Carriage", CARRIAGE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(microwave, "Microwave", BODY, pose, buffers, light, packedOverlay);

        if (turret.beam > 0 && turret.lastDist > 0.0D) {
            renderBeam(turret, pose, buffers, partialTick);
        }

        pose.popPose();
        pose.popPose();
        pose.popPose();
    }

    /** Old {@code BeamPronter} spiral: 8 square tubes spiralling 45 degrees per segment. */
    private static void renderBeam(TurretMaxwellBlockEntity turret, PoseStack pose,
                                   MultiBufferSource buffers, float partialTick) {
        double length = Math.max(0.1D, turret.lastDist - 2.125D);
        int segments = Math.max(1, (int) (turret.lastDist + 1.0D));
        double segLength = length / segments;
        long time = turret.getLevel() == null ? 0L : turret.getLevel().getGameTime();
        VertexConsumer consumer = buffers.getBuffer(BEAM);
        Matrix4f matrix = pose.last().pose();
        for (int spiral = 0; spiral < 8; spiral++) {
            int start = (int) ((time + partialTick) * -50.0D + spiral * 45.0D) % 360;
            renderSpiral(consumer, matrix, 2.125D, segLength, segments, start);
        }
    }

    private static void renderSpiral(VertexConsumer consumer, Matrix4f matrix, double startX,
                                     double segLength, int segments, int start) {
        final double spinner = 0.375D; // old size argument
        final double radius = 0.05D / 2.0D; // old thickness / layers
        double lastX = 0.0D;
        double lastY = 0.0D;
        double lastZ = 0.0D;
        for (int i = 0; i <= segments; i++) {
            double theta = Math.toRadians(start) + Math.toRadians(45.0D) * i;
            double px = startX + segLength * i;
            // Old local (spinner.x, 0, spinner.z) maps to pose (y, z) = (spinner.z, spinner.x).
            double py = -spinner * Math.sin(theta);
            double pz = spinner * Math.cos(theta);
            if (i > 0) {
                for (int layer = 1; layer <= 2; layer++) {
                    double r = radius * layer;
                    quad(consumer, matrix,
                        lastX, lastY + r, lastZ + r, lastX, lastY - r, lastZ + r,
                        px, py - r, pz + r, px, py + r, pz + r);
                    quad(consumer, matrix,
                        lastX, lastY + r, lastZ - r, lastX, lastY - r, lastZ - r,
                        px, py - r, pz - r, px, py + r, pz - r);
                    quad(consumer, matrix,
                        lastX, lastY + r, lastZ + r, lastX, lastY + r, lastZ - r,
                        px, py + r, pz - r, px, py + r, pz + r);
                    quad(consumer, matrix,
                        lastX, lastY - r, lastZ + r, lastX, lastY - r, lastZ - r,
                        px, py - r, pz - r, px, py - r, pz + r);
                }
            }
            lastX = px;
            lastY = py;
            lastZ = pz;
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4) {
        vertex(consumer, matrix, x1, y1, z1);
        vertex(consumer, matrix, x2, y2, z2);
        vertex(consumer, matrix, x3, y3, z3);
        vertex(consumer, matrix, x4, y4, z4);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, double x, double y,
                               double z) {
        consumer.vertex(matrix, (float) x, (float) y, (float) z)
            .color(0.125F, 0.125F, 1.0F, 1.0F)
            .endVertex();
    }

    private static void renderGroup(PanelObj model, String group, ResourceLocation texture,
                                    PoseStack pose, MultiBufferSource buffers, int light,
                                    int overlay) {
        model.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay,
            1.0F, 1.0F, 1.0F);
    }
}
