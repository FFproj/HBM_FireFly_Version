package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201nuclear.common.entity.EntityZirnoxDebris;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Old {@code RenderZirnoxDebris}: the six debris OBJ models, randomly yawed per entity and spun
 * while airborne. The port renders them through hidden model items (the same pattern as the
 * Soyuz/MinerRocket renderers) so the OBJ files load through the standard forge:obj pipeline.
 */
public class ZirnoxDebrisRenderer extends EntityRenderer<EntityZirnoxDebris> {

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public ZirnoxDebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.25F;
    }

    @Override
    public void render(EntityZirnoxDebris entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        double[] shape = modelShape(entity.getDebrisType());
        // Post-rotation lift: after the mesh is centred, its bottom is at -halfHeight; raise it so
        // the lowest vertex rests on the entity y (the ground shadow).
        poseStack.translate(0.0D, shape[3], 0.0D);
        // Old renderer: fixed per-entity yaw plus the interpolated spin around (1,1,1). Rotation
        // must happen while the mesh is centred, otherwise off-centre pieces (shrapnel, blank,
        // exchanger) orbit their model origin and visibly drift from the shadow.
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getId() % 360));
        poseStack.mulPose(new Quaternionf().rotationAxis(
            (float) Math.toRadians(entity.getSpin(partialTick)),
            new Vector3f(1.0F, 1.0F, 1.0F).normalize()));
        // ItemRenderer always shifts item/OBJ models by (-0.5,-0.5,-0.5) because vanilla item
        // models live in [0,1] block space. Cancel it and move the model's own centre to the
        // origin in the same step.
        poseStack.translate(0.5D - shape[0], 0.5D - shape[1], 0.5D - shape[2]);
        itemRenderer.renderStatic(modelFor(entity.getDebrisType()), ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer,
            entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /**
     * Per-type model metrics measured from the OBJ files: {@code {centreX, centreY, centreZ,
     * halfHeight}}. The centre is removed before rotation so every piece spins in place; the
     * half height is added after rotation so the lowest vertex rests on the entity y.
     */
    private static double[] modelShape(EntityZirnoxDebris.DebrisType type) {
        return switch (type) {
            case BLANK -> new double[]{-0.0462D, -0.0416D, -0.0072D, 0.2159D};
            case ELEMENT -> new double[]{0.0000D, 0.0000D, -0.0061D, 0.3750D};
            case SHRAPNEL -> new double[]{0.3402D, 0.2500D, 0.0787D, 0.7500D};
            case GRAPHITE -> new double[]{0.0000D, 0.0000D, 0.0000D, 0.1250D};
            case CONCRETE -> new double[]{0.0729D, -0.0058D, 0.0175D, 0.2935D};
            case EXCHANGER -> new double[]{0.0000D, 0.0195D, -0.0085D, 0.2399D};
        };
    }

    private static ItemStack modelFor(EntityZirnoxDebris.DebrisType type) {
        net.minecraft.world.item.Item item = switch (type) {
            case BLANK -> ModItems.DEBRIS_METAL_MODEL.get();
            case ELEMENT -> ModItems.DEBRIS_ELEMENT_MODEL.get();
            case SHRAPNEL -> ModItems.DEBRIS_SHRAPNEL_MODEL.get();
            case GRAPHITE -> ModItems.DEBRIS_GRAPHITE_MODEL.get();
            case CONCRETE -> ModItems.DEBRIS_CONCRETE_MODEL.get();
            case EXCHANGER -> ModItems.DEBRIS_EXCHANGER_MODEL.get();
        };
        return new ItemStack(item);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityZirnoxDebris entity) {
        return new ResourceLocation("hbm1201nuclear", "textures/entity/debris/element.png");
    }
}
