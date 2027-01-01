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
 * Old Techne {@code ModelGasMask} (64×32): an 8×8×3 face plate, two lenses, an exhale valve and a
 * strap. Only the head exists; the other humanoid parts are empty so the helmet slot renders the
 * mask alone.
 *
 * <p>Box coordinates are the old rotation points (the mask root sat at the head origin) and the
 * old 1.15 render scale is applied in {@link #renderToBuffer}.</p>
 */
public class GasMaskModel extends HumanoidModel<LivingEntity> {

    public GasMaskModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(),
            PartPose.ZERO);

        head.addOrReplaceChild("face",
            CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 8, 8, 3),
            PartPose.offset(-4.0F, -7.9625F, -4.0F));
        head.addOrReplaceChild("lens_left",
            CubeListBuilder.create().texOffs(22, 0).addBox(0.0F, 0.0F, 0.0F, 2, 2, 1),
            PartPose.offset(-3.0F, -4.9625F, -4.5333334F));
        head.addOrReplaceChild("lens_right",
            CubeListBuilder.create().texOffs(22, 0).addBox(0.0F, 0.0F, 0.0F, 2, 2, 1),
            PartPose.offset(1.0F, -4.9625F, -4.5F));
        head.addOrReplaceChild("valve",
            CubeListBuilder.create().texOffs(0, 11).addBox(0.0F, 0.0F, 0.0F, 2, 2, 2),
            PartPose.offsetAndRotation(-1.0F, -2.9625F, -4.0F, -0.7853982F, 0.0F, 0.0F));
        head.addOrReplaceChild("exhale",
            CubeListBuilder.create().texOffs(0, 15).addBox(0.0F, 2.0F, -0.5F, 3, 4, 3),
            PartPose.offsetAndRotation(-1.5F, -2.9625F, -4.0F, -0.7853982F, 0.0F, 0.0F));
        head.addOrReplaceChild("strap",
            CubeListBuilder.create().texOffs(0, 22).addBox(0.0F, 0.0F, 0.0F, 8, 1, 5),
            PartPose.offset(-4.0F, -4.9625F, -1.0F));

        addEmptyBody(root);
        return LayerDefinition.create(mesh, 64, 32);
    }

    static void addEmptyBody(PartDefinition root) {
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        poseStack.scale(1.15F, 1.15F, 1.15F);
        super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay,
            red, green, blue, alpha);
        poseStack.popPose();
    }
}
