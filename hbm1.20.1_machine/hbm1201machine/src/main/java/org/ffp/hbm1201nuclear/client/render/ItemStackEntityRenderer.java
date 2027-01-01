package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Small billboard renderer for the server-simulated effect entities that have no model of their
 * own ({@code firework_rocket}, {@code shrapnel}). Without a registered renderer the client
 * dereferences a null renderer as soon as the entity is in view.
 */
public class ItemStackEntityRenderer<T extends Entity> extends EntityRenderer<T> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("minecraft", "textures/misc/white.png");

    private final ItemRenderer itemRenderer;
    private final ItemStack stack;
    private final float scale;
    private final double yOffset;

    public ItemStackEntityRenderer(EntityRendererProvider.Context context, ItemStack stack,
                                   float scale, double yOffset) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.stack = stack;
        this.scale = scale;
        this.yOffset = yOffset;
        this.shadowRadius = 0.1F;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.translate(0.0D, yOffset, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        pose.scale(scale, scale, scale);
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, packedLight,
            OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
