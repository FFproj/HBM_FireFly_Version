package org.ffp.hbm1201nuclear.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Old Techne {@code ModelM65} (32×32): full head shell, nose/outlet, eye lenses and the screw-on
 * filter. The filter part is hidden unless the worn mask has one installed.
 */
public class M65Model extends HumanoidModel<LivingEntity> {

    /** Old {@code 18/16 × 1.01}. */
    private static final float SCALE = 1.13625F;

    private final ModelPart filter;
    /** Attachment masks render on helmets whose own texture is unrelated, so they bind their own. */
    @org.jetbrains.annotations.Nullable
    private net.minecraft.resources.ResourceLocation textureOverride;

    public M65Model(ModelPart root) {
        super(root);
        this.filter = root.getChild("head").getChild("filter");
    }

    public void setFilterVisible(boolean visible) {
        this.filter.visible = visible;
    }

    public M65Model withTexture(net.minecraft.resources.ResourceLocation texture) {
        this.textureOverride = texture;
        return this;
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(),
            PartPose.ZERO);

        head.addOrReplaceChild("shell",
            CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 8, 8, 8),
            PartPose.offset(-4.0F, -7.5F, -4.0F));
        head.addOrReplaceChild("nose",
            CubeListBuilder.create().texOffs(0, 16).addBox(0.0F, 0.0F, 0.0F, 3, 3, 1),
            PartPose.offset(-1.5F, -3.0F, -5.0F));
        head.addOrReplaceChild("outlet",
            CubeListBuilder.create().texOffs(0, 20).addBox(0.0F, -2.0F, 0.0F, 2, 2, 1),
            PartPose.offsetAndRotation(-1.0F, -3.0F, -5.0F, -0.4799655F, 0.0F, 0.0F));
        head.addOrReplaceChild("nose_slope",
            CubeListBuilder.create().texOffs(8, 16).addBox(0.0F, 0.0F, -2.0F, 3, 2, 2),
            PartPose.offsetAndRotation(-1.5F, -1.5F, -4.0F, 0.6108652F, 0.0F, 0.0F));
        head.addOrReplaceChild("eye_left",
            CubeListBuilder.create().texOffs(0, 23).addBox(0.0F, 0.0F, 0.0F, 3, 3, 0),
            PartPose.offset(-3.5F, -5.5F, -4.2F));
        head.addOrReplaceChild("eye_right",
            CubeListBuilder.create().texOffs(0, 26).addBox(0.0F, 0.0F, 0.0F, 3, 3, 0),
            PartPose.offset(0.5F, -5.5F, -4.2F));
        head.addOrReplaceChild("screw",
            CubeListBuilder.create().texOffs(6, 20).addBox(0.0F, 0.0F, 0.0F, 2, 2, 1),
            PartPose.offset(-1.0F, -2.7F, -6.0F));

        PartDefinition filter = head.addOrReplaceChild("filter", CubeListBuilder.create(),
            PartPose.ZERO);
        filter.addOrReplaceChild("connector",
            CubeListBuilder.create().texOffs(6, 23).addBox(0.0F, 0.0F, -3.0F, 2, 2, 1),
            PartPose.offsetAndRotation(-1.0F, -1.5F, -4.0F, 0.6108652F, 0.0F, 0.0F));
        filter.addOrReplaceChild("body_small",
            CubeListBuilder.create().texOffs(18, 21).addBox(0.0F, -1.0F, -5.0F, 3, 4, 2),
            PartPose.offsetAndRotation(-1.5F, -1.5F, -4.0F, 0.6108652F, 0.0F, 0.0F));
        filter.addOrReplaceChild("body_large",
            CubeListBuilder.create().texOffs(18, 16).addBox(0.0F, -0.5F, -5.0F, 4, 3, 2),
            PartPose.offsetAndRotation(-2.0F, -1.5F, -4.0F, 0.6108652F, 0.0F, 0.0F));

        GasMaskModel.addEmptyBody(root);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        VertexConsumer consumer = buffer;
        if (textureOverride != null) {
            consumer = net.minecraft.client.Minecraft.getInstance().renderBuffers()
                .bufferSource().getBuffer(
                    net.minecraft.client.renderer.RenderType.armorCutoutNoCull(textureOverride));
        }
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        super.renderToBuffer(poseStack, consumer, packedLight, packedOverlay,
            red, green, blue, alpha);
        poseStack.popPose();
    }
}
