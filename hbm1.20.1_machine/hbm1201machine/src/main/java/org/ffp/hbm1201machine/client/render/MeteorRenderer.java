package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.entity.MeteorEntity;
import org.ffp.hbm1201machine.common.init.ModBlocks;

/** Renders the falling meteor as a scaled meteorite block (old RenderMeteor used a sphere model). */
public class MeteorRenderer extends EntityRenderer<MeteorEntity> {

    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 2.0F;
    }

    @Override
    public void render(MeteorEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(-1.5D, -1.5D, -1.5D);
        poseStack.scale(3.0F, 3.0F, 3.0F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
            ModBlocks.METEOR_BLOCKS.get("block_meteor").get().defaultBlockState(),
            poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MeteorEntity entity) {
        return new ResourceLocation("hbm1201machine", "textures/block/meteor.png");
    }
}
