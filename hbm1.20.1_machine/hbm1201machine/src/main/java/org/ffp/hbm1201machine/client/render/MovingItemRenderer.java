package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.ffp.hbm1201machine.common.entity.EntityMovingItem;

/** Renders a moving conveyor item as the contained item stack (old EntityItem cache). */
public class MovingItemRenderer extends EntityRenderer<EntityMovingItem> {

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public MovingItemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.15F;
    }

    @Override
    public void render(EntityMovingItem entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.1875D, 0.0D);
        poseStack.scale(0.5F, 0.5F, 0.5F);
        itemRenderer.renderStatic(entity.getItemStack(), ItemDisplayContext.GROUND, packedLight,
            OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMovingItem entity) {
        return new ResourceLocation("hbm1201machine", "textures/item/sat_chip.png");
    }
}
