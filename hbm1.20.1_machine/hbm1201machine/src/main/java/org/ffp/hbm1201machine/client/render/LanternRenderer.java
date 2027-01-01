package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.blockentity.LanternBlockEntity;

/**
 * Old {@code RenderLantern}: the five-tall post OBJ at the core cell. {@code Lantern} is the
 * ordinary cutout body; {@code Light} is the warm lamp, drawn fullbright with the old wall-clock
 * pulse {@code (sin(millis/200)/2+0.5)} scaled into 0.9..1.0 over (1, 1, 0.7).
 */
public final class LanternRenderer implements BlockEntityRenderer<LanternBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/deco/lantern.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/deco/lantern.png");
    private static final ResourceLocation LAMP_TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/misc/white.png");

    public LanternRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LanternBlockEntity lantern, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        model.renderShaded("Lantern", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
            packedLight, packedOverlay, 1.0F, 1.0F, 1.0F);
        float mult = (float) (Math.sin(System.currentTimeMillis() / 200D) / 2D + 0.5D) * 0.1F + 0.9F;
        model.renderShaded("Light", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(LAMP_TEXTURE)),
            LightTexture.FULL_BRIGHT, packedOverlay, mult, mult, 0.7F * mult);
        pose.popPose();
    }

    @Override
    public boolean shouldRender(LanternBlockEntity lantern, Vec3 cameraPosition) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/lantern")
                    .warn("[lantern] missing OBJ {}", MODEL);
            }
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(TEXTURE).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/lantern")
                    .warn("[lantern] missing texture {}", TEXTURE);
            }
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(LAMP_TEXTURE).isEmpty()) {
                org.slf4j.LoggerFactory.getLogger("hbm1201machine/lantern")
                    .warn("[lantern] missing texture {}", LAMP_TEXTURE);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("hbm1201machine/lantern")
                .warn("[lantern] validation failed: {}", e.toString());
        }
    }
}
