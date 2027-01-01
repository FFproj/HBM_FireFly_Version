package org.ffp.hbm1201nuclear.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import net.minecraft.world.item.ArmorItem;

import java.util.List;

/**
 * Renders one slot of an old OBJ power-armour suit.
 *
 * <p>The baked humanoid parts are empty: they exist only so Forge's
 * {@code copyModelProperties} can push the player's animated rotations into this model. Each OBJ
 * group is then drawn with the old {@code ModelRendererObj} transform:
 * {@code T(+pivot) · Rz · Ry · Rx · T(-pivot) · S(1/16)}, so group vertices stay in absolute
 * model space and only rotate around the limb pivot.</p>
 */
public class ObjArmorModel extends HumanoidModel<LivingEntity> {

    public enum Part { HEAD, BODY, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG }

    public record Group(String name, ResourceLocation texture, Part part,
                        boolean emissive) {

        public Group(String name, ResourceLocation texture, Part part) {
            this(name, texture, part, false);
        }
    }

    private final ArmorObj obj;
    private final ArmorItem.Type type;
    private final List<Group> groups;

    public ObjArmorModel(ArmorObj obj, ArmorItem.Type type, List<Group> groups) {
        super(emptyRoot());
        this.obj = obj;
        this.type = type;
        this.groups = groups;
    }

    /** A fresh empty rig per model instance; parts are shared state during rendering. */
    private static ModelPart emptyRoot() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    public ArmorItem.Type type() {
        return type;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer ignored, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        // The layer hands us one consumer bound to the material texture; OBJ suits need one
        // texture per part, so draw into the shared entity batch instead.
        MultiBufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Group group : groups) {
            VertexConsumer consumer = buffers.getBuffer(
                RenderType.armorCutoutNoCull(group.texture()));
            pose.pushPose();
            applyPart(pose, group.part());
            pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
            // Emissive groups (no9 lamp) use full brightness and the old yellow-white tint.
            int light = group.emissive() ? 0xF000F0 : packedLight;
            float r = group.emissive() ? 1.0F : red;
            float g = group.emissive() ? 1.0F : green;
            float b = group.emissive() ? 0.8F : blue;
            obj.render(group.name(), pose, consumer, light, packedOverlay, r, g, b, alpha);
            pose.popPose();
        }
    }

    private void applyPart(PoseStack pose, Part part) {
        ModelPart modelPart;
        float px;
        float py;
        float pz;
        switch (part) {
            case HEAD -> {
                modelPart = head;
                px = 0.0F;
                py = 0.0F;
                pz = 0.0F;
            }
            case BODY -> {
                modelPart = body;
                px = 0.0F;
                py = 0.0F;
                pz = 0.0F;
            }
            case LEFT_ARM -> {
                modelPart = leftArm;
                px = 5.0F;
                py = 2.0F;
                pz = 0.0F;
            }
            case RIGHT_ARM -> {
                modelPart = rightArm;
                px = -5.0F;
                py = 2.0F;
                pz = 0.0F;
            }
            case LEFT_LEG -> {
                modelPart = leftLeg;
                px = 1.9F;
                py = 12.0F;
                pz = 0.0F;
            }
            default -> {
                modelPart = rightLeg;
                px = -1.9F;
                py = 12.0F;
                pz = 0.0F;
            }
        }

        pose.translate(px / 16.0F, py / 16.0F, pz / 16.0F);
        pose.mulPose(Axis.ZP.rotation(modelPart.zRot));
        pose.mulPose(Axis.YP.rotation(modelPart.yRot));
        pose.mulPose(Axis.XP.rotation(modelPart.xRot));
        pose.translate(-px / 16.0F, -py / 16.0F, -pz / 16.0F);
    }
}
