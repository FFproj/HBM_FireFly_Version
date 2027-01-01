package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import com.fireflytech.core.api.radar.RadarTarget;
import com.fireflytech.core.client.radar.RadarClientData;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Blips of the radar screen, ported from {@code RenderRadarScreen}.
 *
 * <p>The old renderer drew an 8x8 blip sprite per target on the screen surface, mapped by
 * {@code (target - radar) / (range + 1) * 0.875}. The port model is rotated 90 degrees relative to
 * the old one (the surface now lies in the z=0.875 plane, spanning x/y), so the horizontal offset
 * maps to model X and the vertical offset to model Y (south = down, matching the old
 * {@code 1 - sZ}). The blockstate facing rotation is applied the same way the other in-world
 * overlay controllers do it.
 *
 * <p>An unlinked screen draws the old animated static: one random 40x40 tile from the sheet's
 * right column (216, 118..198) stretched over the whole display face, redrawn every frame.
 * A linked screen draws the old sweep band: a textureless smooth-shaded quad that travels from
 * the top of the face to the bottom over 56 ticks (alpha 0 at the leading edge, 50 at the tail),
 * behind the blips.
 */
public final class RadarScreenController implements AnimationController {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Hbm1201machine.MODID,
        "textures/gui/machine/gui_radar_nt.png");
    private static final float SHEET = 1.0F / 256.0F;
    /** Blip atlas: 8x8 sprites at u=216, v=blipLevel*8. */
    private static final float BLIP_U = 216.0F;
    /** Half size of an 8px blip in block units (old {@code size = 0.0625}). */
    private static final float BLIP_HALF = 0.0625F;
    /** Screen surface is at z=0.875; draw just in front of it. */
    private static final float SCREEN_Z = 0.88F;
    private static final float MAP_EXTENT = 0.875F;
    /** Sweep band sits a hair behind the blips so depth testing keeps the blips on top. */
    private static final float SWEEP_Z = 0.879F;
    /** Sweep cycle: 56 ticks to travel the face, 30 ticks per block of travel (old constants). */
    private static final double SWEEP_PERIOD = 56.0D;
    private static final double SWEEP_SPEED = 30.0D;

    private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();

    /**
     * Old sweep band was drawn with {@code glDisable(GL_TEXTURE_2D)} + {@code glDepthMask(false)}
     * + alpha blend, i.e. pure vertex colour and no depth writes. Vanilla's {@code lightning()}
     * type is position+colour too, but it redirects the batch into the weather framebuffer; this
     * one writes into the normal target.
     */
    private static final RenderType SWEEP = RenderType.create(
        "hbm1201machine:radar_sweep",
        DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.QUADS,
        256, false, true,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(
                GameRenderer::getPositionColorShader))
            .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                "translucent_transparency", () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                }, () -> {
                    RenderSystem.disableBlend();
                    RenderSystem.defaultBlendFunc();
                }))
            .setCullState(new RenderStateShard.CullStateShard(false))
            .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
            .createCompositeState(false));

    @Override
    public void render(AnimationContext context) {
        RadarClientData.Snapshot snapshot = RadarClientData.get(context.pos());

        PoseStack pose = context.pose();
        pose.pushPose();
        // Match the blockstate y rotation around the block centre (same convention as
        // FluidHazardLabelsController: vanilla model y is a negative pose rotation).
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-context.yRotation()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        try {
            if (!snapshot.linked()) {
                VertexConsumer out = context.buffers().getBuffer(TYPES.computeIfAbsent(TEXTURE,
                    RenderType::entityCutoutNoCull));
                drawStatic(out, pose);
                return;
            }
            drawSweep(context, pose);
            if (snapshot.targets().isEmpty()) return;

            VertexConsumer out = context.buffers().getBuffer(TYPES.computeIfAbsent(TEXTURE,
                RenderType::entityCutoutNoCull));
            double scale = MAP_EXTENT / (double) (snapshot.range() + 1);
            for (RadarTarget entry : snapshot.targets()) {
                float x = (float) ((entry.x() - snapshot.refX()) * scale);
                float y = 1.0F - (float) ((entry.z() - snapshot.refZ()) * scale);
                blip(out, pose, x, y, entry.blipLevel());
            }
        } finally {
            pose.popPose();
        }
    }

    /**
     * Old {@code RenderRadarScreen} linked branch: a 0.125 tall band spanning the full width,
     * {@code y = 2 - offset} with {@code offset = (worldTime % 56 + partialTick) / 30}, smooth
     * shaded from alpha 0 (leading edge) to alpha 50 (tail). The old code disabled
     * {@code GL_TEXTURE_2D} before drawing, so the quad is pure vertex colour.
     */
    private static void drawSweep(AnimationContext context, PoseStack pose) {
        double offset = (context.time() % SWEEP_PERIOD) / SWEEP_SPEED;
        float top = (float) (2.0D - offset);
        float bottom = top - 0.125F;
        VertexConsumer out = context.buffers().getBuffer(SWEEP);
        Matrix4f matrix = pose.last().pose();
        float tail = 50.0F / 255.0F;
        // Winding faces +z (the display face) so back-face culling would not matter either way.
        sweepVertex(out, matrix, -MAP_EXTENT, bottom, tail);
        sweepVertex(out, matrix, MAP_EXTENT, bottom, tail);
        sweepVertex(out, matrix, MAP_EXTENT, top, 0.0F);
        sweepVertex(out, matrix, -MAP_EXTENT, top, 0.0F);
    }

    private static void sweepVertex(VertexConsumer out, Matrix4f matrix, float x, float y,
                                    float alpha) {
        out.vertex(matrix, x, y, SWEEP_Z)
            .color(0.0F, 1.0F, 0.0F, alpha)
            .endVertex();
    }

    /**
     * Old {@code RenderRadarScreen} unlinked branch: a random 40x40 noise tile stretched over the
     * whole face (216..256, v = 118 + rand(81) .. +40), so it animates like TV static.
     */
    private static void drawStatic(VertexConsumer out, PoseStack pose) {
        int offset = 118 + ThreadLocalRandom.current().nextInt(81);
        float u0 = 216.0F * SHEET;
        float u1 = 256.0F * SHEET;
        float v0 = offset * SHEET;
        float v1 = (offset + 40.0F) * SHEET;
        float x0 = -MAP_EXTENT;
        float x1 = MAP_EXTENT;
        float y0 = 0.125F;
        float y1 = 1.875F;
        vertex(out, pose, x0, y1, u0, v1);
        vertex(out, pose, x1, y1, u1, v1);
        vertex(out, pose, x1, y0, u1, v0);
        vertex(out, pose, x0, y0, u0, v0);
    }

    private static void blip(VertexConsumer out, PoseStack pose, float x, float y, int level) {
        float x0 = x - BLIP_HALF;
        float x1 = x + BLIP_HALF;
        float y0 = y - BLIP_HALF;
        float y1 = y + BLIP_HALF;
        float u0 = BLIP_U * SHEET;
        float u1 = (BLIP_U + 8.0F) * SHEET;
        float v0 = (level * 8.0F) * SHEET;
        float v1 = (level * 8.0F + 8.0F) * SHEET;
        vertex(out, pose, x0, y1, u0, v1);
        vertex(out, pose, x1, y1, u1, v1);
        vertex(out, pose, x1, y0, u1, v0);
        vertex(out, pose, x0, y0, u0, v0);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y,
                               float u, float v) {
        out.vertex(pose.last().pose(), x, y, SCREEN_Z)
            .color(255, 255, 255, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(LightTexture.FULL_BRIGHT)
            .normal(pose.last().normal(), 0.0F, 0.0F, 1.0F)
            .endVertex();
    }
}
