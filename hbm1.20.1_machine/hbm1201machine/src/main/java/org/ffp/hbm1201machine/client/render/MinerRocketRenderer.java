package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.entity.EntityMinerRocket;
import org.ffp.hbm1201machine.common.init.ModItems;

/**
 * MVP cargo lander renderer: draws the {@code sat_miner} item scaled to the 1x3 entity. The old
 * {@code RenderMinerRocket} used {@code models/minerRocket.obj}; porting that OBJ to an entity
 * model is deferred (the lander is mostly seen at y=300 / during descent).
 */
public class MinerRocketRenderer extends EntityRenderer<EntityMinerRocket> {

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public MinerRocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(EntityMinerRocket entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        itemRenderer.renderStatic(new ItemStack(ModItems.MINER_ROCKET_MODEL.get()),
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer,
            entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMinerRocket entity) {
        return new ResourceLocation("hbm1201machine", "textures/item/sat_miner.png");
    }
}
