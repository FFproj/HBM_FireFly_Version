package org.ffp.hbm1201nuclear.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Old {@code ModelJetPack}: a Techne {@code ModelBiped} with the pack boxes attached to the body
 * (32×32 texture). The four jetpack items only differ by texture.
 *
 * <p>The old {@code convertToChild} pass cancels the parent's {@code z = -2} offset, so the boxes
 * land at their own model-space coordinates (pack at {@code y 3..9}, tanks behind the torso at
 * {@code z 0.5..3.5}). Those values are copied unchanged.</p>
 */
public final class JetpackArmorModel extends HumanoidModel<LivingEntity> {

    private static final Map<ResourceLocation, JetpackArmorModel> CACHE = new HashMap<>();

    private final ResourceLocation texture;

    private JetpackArmorModel(ResourceLocation texture) {
        super(build());
        this.texture = texture;
    }

    public static JetpackArmorModel of(ResourceLocation texture) {
        return CACHE.computeIfAbsent(texture, JetpackArmorModel::new);
    }

    private static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(),
            PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        body.addOrReplaceChild("pack", box(12, 10, -2.0F, 3.0F, 0.0F, 4, 6, 1), PartPose.ZERO);
        body.addOrReplaceChild("tank1", box(0, 0, 0.5F, 2.0F, 0.5F, 3, 8, 3), PartPose.ZERO);
        body.addOrReplaceChild("tank2", box(0, 11, -3.5F, 2.0F, 0.5F, 3, 8, 3), PartPose.ZERO);
        body.addOrReplaceChild("tip1", box(0, 22, 1.0F, 1.0F, 1.0F, 2, 1, 2), PartPose.ZERO);
        body.addOrReplaceChild("tip2", box(0, 25, -3.0F, 1.0F, 1.0F, 2, 1, 2), PartPose.ZERO);
        body.addOrReplaceChild("duct1", box(8, 22, 1.0F, 9.5F, 1.0F, 2, 1, 2), PartPose.ZERO);
        body.addOrReplaceChild("duct2", box(8, 25, -3.0F, 9.5F, 1.0F, 2, 1, 2), PartPose.ZERO);
        body.addOrReplaceChild("thruster1", box(12, 0, 0.5F, 10.5F, 0.5F, 3, 2, 3), PartPose.ZERO);
        body.addOrReplaceChild("thruster2", box(12, 5, -3.5F, 10.5F, 0.5F, 3, 2, 3), PartPose.ZERO);

        return LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    /** Old {@code ModelRenderer.mirror = true} was set on every box. */
    private static CubeListBuilder box(int u, int v, float x, float y, float z,
                                       int w, int h, int d) {
        return CubeListBuilder.create().texOffs(u, v).mirror().addBox(x, y, z, w, h, d);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer ignored, int packedLight,
                               int packedOverlay, float red, float green, float blue,
                               float alpha) {
        // The layer's consumer is bound to the material texture; the jetpack uses its own PNG.
        MultiBufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.armorCutoutNoCull(texture));
        body.render(pose, consumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
