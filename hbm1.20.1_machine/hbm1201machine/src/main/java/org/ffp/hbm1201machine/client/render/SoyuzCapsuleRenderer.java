package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.entity.EntitySoyuzCapsule;
import org.ffp.hbm1201machine.common.init.ModItems;

/**
 * Old {@code RenderSoyuzCapsule}: {@code soyuz_lander.obj}'s Capsule and Chute parts, swinging
 * around a pivot at y=7 with a ±5 degree roll/pitch cycle driven by world time.
 *
 * <pre>
 * time  = (worldTime * 0.05) % 2pi + partial * 0.05
 * roll  = sin(time) * 5
 * pitch = sin(time + pi/2) * 5
 * </pre>
 *
 * <p>As with the Soyuz rocket, the OBJ is pulled through hidden item models rendered in
 * {@link ItemDisplayContext#NONE}; the model is authored in block units with the entity origin at
 * the capsule's bottom.
 */
public class SoyuzCapsuleRenderer extends EntityRenderer<EntitySoyuzCapsule> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine", "textures/block/soyuz_lander.png");
    private static final float PIVOT = 7.0F;
    private static final float SWAY_DEGREES = 5.0F;

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public SoyuzCapsuleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(EntitySoyuzCapsule entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        double time = (entity.level().getGameTime() * 0.05D) % (Math.PI * 2.0D)
            + partialTick * 0.05D;
        float roll = (float) (Math.sin(time) * SWAY_DEGREES);
        float pitch = (float) (Math.sin(time + Math.PI * 0.5D) * SWAY_DEGREES);

        poseStack.pushPose();
        poseStack.translate(0.0D, PIVOT, 0.0D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.translate(0.0D, -PIVOT, 0.0D);

        renderPart(entity, ModItems.SOYUZ_LANDER_CAPSULE_MODEL.get(), poseStack, buffer,
            packedLight);
        renderPart(entity, ModItems.SOYUZ_LANDER_CHUTE_MODEL.get(), poseStack, buffer,
            packedLight);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void renderPart(EntitySoyuzCapsule entity, net.minecraft.world.item.Item item,
                            PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        itemRenderer.renderStatic(new ItemStack(item), ItemDisplayContext.NONE, packedLight,
            OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySoyuzCapsule entity) {
        return TEXTURE;
    }
}
