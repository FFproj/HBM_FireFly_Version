package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * BAT9000 sight windows, ported from the tail of the old {@code RenderBAT9000}: four untextured
 * quads at x/z = centre +- 2.2, spanning z/x +-0.5 and rising from y = 1.5 to 1.5 + fill * 1.5.
 * The tank shell has a window on each of the four sides, and the coloured box behind it is what
 * showed the fill level.
 *
 * <p>Drawn with a flat white texture and the fluid colour (the old renderer disabled texture and
 * lighting), fullbright, no culling — the box is seen from outside the window.
 */
public final class FluidLevelBoxController implements AnimationController {

    private static final ResourceLocation WHITE = new ResourceLocation(Hbm1201machine.MODID,
        "textures/models/misc/fluid_white.png");
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(WHITE);

    /** Model space: the BAT9000 model is centred on the master block centre (0.5, 0.5). */
    private static final float CENTRE_X = 0.5F;
    private static final float CENTRE_Z = 0.5F;
    /** Old RenderBAT9000: off = 2.2, bottom y = 1.5, full height 1.5. */
    private static final float OFFSET = 2.2F;
    private static final float BOTTOM = 1.5F;
    private static final float HEIGHT = 1.5F;

    @Override
    public void render(AnimationContext context) {
        MachineRenderState state = context.state();
        if (state.fluidType() == null) return;
        float fill = Math.min(1.0F, Math.max(0.0F, state.fill()));
        if (fill <= 0.0F) return;

        int color = state.fluidColor() & 0xFFFFFF;
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;

        float y0 = BOTTOM;
        float y1 = BOTTOM + HEIGHT * fill;
        float x0 = CENTRE_X - OFFSET;
        float x1 = CENTRE_X + OFFSET;
        float z0 = CENTRE_Z - OFFSET;
        float z1 = CENTRE_Z + OFFSET;

        VertexConsumer out = context.buffers().getBuffer(TYPE);
        PoseStack.Pose pose = context.pose().last();
        // x-facing panes (seen through the east/west windows)
        quad(out, pose, new float[][]{
            {x0, y0, 0.0F}, {x0, y0, 1.0F}, {x0, y1, 1.0F}, {x0, y1, 0.0F}}, red, green, blue);
        quad(out, pose, new float[][]{
            {x1, y0, 0.0F}, {x1, y0, 1.0F}, {x1, y1, 1.0F}, {x1, y1, 0.0F}}, red, green, blue);
        // z-facing panes (north/south windows)
        quad(out, pose, new float[][]{
            {0.0F, y0, z0}, {1.0F, y0, z0}, {1.0F, y1, z0}, {0.0F, y1, z0}}, red, green, blue);
        quad(out, pose, new float[][]{
            {0.0F, y0, z1}, {1.0F, y0, z1}, {1.0F, y1, z1}, {0.0F, y1, z1}}, red, green, blue);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float[][] corners,
                             float red, float green, float blue) {
        for (float[] corner : corners) {
            out.vertex(pose.pose(), corner[0], corner[1], corner[2])
                .color((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F), 255)
                .uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
                .endVertex();
        }
    }
}
