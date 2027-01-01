package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ffp.hbm1201machine.common.entity.EntityRbmkDebris;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Old {@code RenderRBMKDebris}: six debris OBJ models. Each piece is yawed by its entity id and
 * spun around (1,1,1) while airborne; the meshes are already authored around their origin, so
 * the old transform only adds the 0.125 lift.
 */
public final class RbmkDebrisRenderer extends EntityRenderer<EntityRbmkDebris> {

    private static final String[] MODEL_NAMES = {
        "deb_blank", "deb_element", "deb_fuel", "deb_rod", "deb_graphite", "deb_lid"
    };

    /** Same order as {@link EntityRbmkDebris.DebrisType}: BLANK, ELEMENT, FUEL, ROD, GRAPHITE, LID. */
    private static final ResourceLocation[] TEXTURES = {
        new ResourceLocation("hbm1201machine", "textures/block/rbmk/rbmk_blank_side.png"),
        new ResourceLocation("hbm1201machine", "textures/block/rbmk/rbmk_element_side.png"),
        new ResourceLocation("hbm1201machine", "textures/block/rbmk/rbmk_element_fuel.png"),
        new ResourceLocation("hbm1201machine", "textures/block/rbmk/rbmk_control.png"),
        new ResourceLocation("hbm1201machine", "textures/block/block_graphite.png"),
        new ResourceLocation("hbm1201machine",
            "textures/block/rbmk/rbmk_blank_cover_top.png")
    };

    private static final PanelObj[] MODELS = new PanelObj[MODEL_NAMES.length];

    public RbmkDebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.25F;
    }

    private static PanelObj model(int index) {
        PanelObj cached = MODELS[index];
        if (cached == null) {
            cached = PanelObj.get(new ResourceLocation("hbm1201machine",
                "models/projectiles/" + MODEL_NAMES[index] + ".obj"));
            MODELS[index] = cached;
        }
        return cached;
    }

    @Override
    public void render(EntityRbmkDebris entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        int index = entity.getDebrisType().ordinal();
        PanelObj model = model(index);
        if (model.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.0D, 0.125D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(entity.getId() % 360));
        pose.mulPose(new Quaternionf().rotationAxis(
            (float) Math.toRadians(entity.getSpin(partialTick)),
            new Vector3f(1.0F, 1.0F, 1.0F).normalize()));
        model.renderAll(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES[index])),
            packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityRbmkDebris entity) {
        return TEXTURES[entity.getDebrisType().ordinal()];
    }
}
