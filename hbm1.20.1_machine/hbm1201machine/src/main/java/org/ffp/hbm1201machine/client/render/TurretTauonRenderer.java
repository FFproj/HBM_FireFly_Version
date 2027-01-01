package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.ffp.hbm1201machine.common.blockentity.TurretTauonBlockEntity;
import org.joml.Matrix4f;

/**
 * Old {@code RenderTurretTauon}: Chekhov base and carriage, the tauon gun pitched around y=1.5,
 * the rotor spinning around y=1.375 and the amber beam toward the last target. The old renderer
 * used {@code BeamPronter}; this port draws an animated two-quad beam in the same colours.
 */
public class TurretTauonRenderer implements BlockEntityRenderer<TurretTauonBlockEntity> {

    private static final ResourceLocation FRAME = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_chekhov.obj");
    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_tauon.obj");
    private static final ResourceLocation BASE = tex("base");
    private static final ResourceLocation CARRIAGE = tex("carriage");
    private static final ResourceLocation TAUON = tex("tauon");
    private static final float PIVOT_Y = 1.5F;
    private static final float ROTOR_Y = 1.375F;

    public TurretTauonRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    @Override
    public void render(TurretTauonBlockEntity turret, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj frame = PanelObj.get(FRAME);
        PanelObj model = PanelObj.get(MODEL);
        if (frame.isEmpty() || model.isEmpty()) return;

        int light = turret.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(turret.getLevel(), turret.getBlockPos().above());
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float spin = Mth.lerp(partialTick, turret.prevSpin, turret.spin);

        pose.pushPose();
        pose.translate(1.0D, 0.0D, 1.0D);
        renderGroup(frame, "Base", BASE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        renderGroup(frame, "Carriage", CARRIAGE, pose, buffers, light, packedOverlay);

        pose.pushPose();
        pose.translate(0.0D, PIVOT_Y, 0.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.translate(0.0D, -PIVOT_Y, 0.0D);
        renderGroup(model, "Cannon", TAUON, pose, buffers, light, packedOverlay);

        if (turret.beam > 0 && turret.lastDist > 0.0D) {
            renderBeam(turret, pose, buffers, partialTick);
        }

        pose.pushPose();
        pose.translate(0.0D, ROTOR_Y, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(-spin));
        pose.translate(0.0D, -ROTOR_Y, 0.0D);
        renderGroup(model, "Rotor", TAUON, pose, buffers, light, packedOverlay);
        pose.popPose();

        pose.popPose();
        pose.popPose();
        pose.popPose();
    }

    /** Amber line from the gun pivot (old {@code BeamPronter}, colours 0xffa200/0xffd000). */
    private static void renderBeam(TurretTauonBlockEntity turret, PoseStack pose,
                                   MultiBufferSource buffers, float partialTick) {
        double start = PIVOT_Y - 0.05D;
        double end = Math.max(start + 0.5D, turret.lastDist);
        double half = 0.06D;
        double wobble = 0.05D * Math.sin((turret.getLevel() == null ? 0
            : turret.getLevel().getGameTime() + partialTick) * 0.9D);
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f matrix = pose.last().pose();
        // Vertical and horizontal crossed quads running along local +X at the pitch pivot.
        beamQuad(consumer, matrix, start, end, PIVOT_Y + wobble, half, true);
        beamQuad(consumer, matrix, start, end, PIVOT_Y + wobble, half, false);
    }

    private static void beamQuad(VertexConsumer consumer, Matrix4f matrix, double start,
                                 double end, double y, double half, boolean vertical) {
        if (vertical) {
            vertex(consumer, matrix, start, y - half, 0.0D, 0.45F);
            vertex(consumer, matrix, end, y - half, 0.0D, 0.05F);
            vertex(consumer, matrix, end, y + half, 0.0D, 0.05F);
            vertex(consumer, matrix, start, y + half, 0.0D, 0.45F);
        } else {
            vertex(consumer, matrix, start, y, -half, 0.45F);
            vertex(consumer, matrix, end, y, -half, 0.05F);
            vertex(consumer, matrix, end, y, half, 0.05F);
            vertex(consumer, matrix, start, y, half, 0.45F);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, double x, double y,
                               double z, float alpha) {
        consumer.vertex(matrix, (float) x, (float) y, (float) z)
            .color(1.0F, 0.66F, 0.05F, alpha)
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
