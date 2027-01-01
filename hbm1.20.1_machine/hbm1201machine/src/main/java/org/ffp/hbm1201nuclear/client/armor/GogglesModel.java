package org.ffp.hbm1201nuclear.client.armor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Old Techne {@code ModelGoggles} (64×32): a strap, lens band, two eye cups and a nose bridge.
 * The old model had no extra render scale.
 */
public class GogglesModel extends HumanoidModel<LivingEntity> {

    public GogglesModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(),
            PartPose.ZERO);

        head.addOrReplaceChild("strap",
            CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 9, 3, 1),
            PartPose.offset(-4.5F, -5.0F, -4.5F));
        head.addOrReplaceChild("band",
            CubeListBuilder.create().texOffs(0, 4).addBox(0.0F, 0.0F, 0.0F, 9, 2, 5),
            PartPose.offset(-4.5F, -5.0F, -3.5F));
        head.addOrReplaceChild("eye_left",
            CubeListBuilder.create().texOffs(26, 0).addBox(0.0F, 0.0F, 0.0F, 2, 2, 1),
            PartPose.offset(1.0F, -4.5F, -5.0F));
        head.addOrReplaceChild("eye_right",
            CubeListBuilder.create().texOffs(20, 0).addBox(0.0F, 0.0F, 0.0F, 2, 2, 1),
            PartPose.offset(-3.0F, -4.5F, -5.0F));
        head.addOrReplaceChild("bridge",
            CubeListBuilder.create().texOffs(0, 11).addBox(0.0F, 0.0F, 0.0F, 9, 1, 4),
            PartPose.offset(-4.5F, -5.0F, 0.5F));

        GasMaskModel.addEmptyBody(root);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
