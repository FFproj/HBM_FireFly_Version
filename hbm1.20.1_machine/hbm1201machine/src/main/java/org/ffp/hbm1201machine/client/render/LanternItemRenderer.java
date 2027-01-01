package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Old {@code RenderLantern} item icon: the same post OBJ as the placed block, centered and scaled
 * into the inventory slot. Unlike the placed lamp, the item leaves lighting on and shades both
 * groups; the lamp still breathes with the wall-clock pulse.
 */
public final class LanternItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static LanternItemRenderer instance;

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/deco/lantern.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/deco/lantern.png");
    private static final ResourceLocation LAMP_TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/models/misc/white.png");

    private LanternItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels());
    }

    public static LanternItemRenderer instance() {
        if (instance == null) instance = new LanternItemRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        pose.pushPose();
        pose.scale(0.17F, 0.17F, 0.17F);
        pose.translate(0.0D, -2.625D, 0.0D);
        model.renderShaded("Lantern", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
            light, overlay, 1.0F, 1.0F, 1.0F);
        float mult = (float) (Math.sin(System.currentTimeMillis() / 200D) / 2D + 0.5D) * 0.1F + 0.9F;
        model.renderShaded("Light", pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(LAMP_TEXTURE)),
            light, overlay, mult, mult, 0.7F * mult);
        pose.popPose();
    }
}
