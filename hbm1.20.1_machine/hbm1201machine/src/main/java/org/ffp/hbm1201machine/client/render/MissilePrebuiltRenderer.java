package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.entity.EntityMissilePrebuilt;

/**
 * The 28 pre-assembled missiles use the old {@code RenderMissile*} OBJ hulls; anything without a
 * mapping falls back to the item sprite, oriented along the flight path.
 */
public class MissilePrebuiltRenderer extends EntityRenderer<EntityMissilePrebuilt> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine", "textures/item/missile_generic.png");

    private final ItemRenderer itemRenderer;

    public MissilePrebuiltRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(EntityMissilePrebuilt entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        ItemStack stack = entity.visualStack();
        MissilePrebuiltVisuals.Visual visual = MissilePrebuiltVisuals.get(stack);
        // Entity rotation is only refreshed once per tick; blend it with the entity's
        // interpolated position or the model visibly hops at 20 tps.
        float yaw = net.minecraft.util.Mth.rotLerp(partialTick, entity.yRotO,
            entity.getYRot());
        float pitch = net.minecraft.util.Mth.lerp(partialTick, entity.xRotO,
            entity.getXRot());

        pose.pushPose();
        if (visual != null) {
            // Old RenderMissileGeneric pattern: model +Y follows the flight vector.
            pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(pitch));
            pose.mulPose(Axis.YN.rotationDegrees(yaw - 90.0F));
            MissilePrebuiltVisuals.render(visual, pose, buffers, packedLight,
                OverlayTexture.NO_OVERLAY);
        } else {
            pose.translate(0.0D, 0.5D, 0.0D);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.scale(1.5F, 1.5F, 1.5F);
            itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(),
                entity.getId());
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMissilePrebuilt entity) {
        return TEXTURE;
    }
}
