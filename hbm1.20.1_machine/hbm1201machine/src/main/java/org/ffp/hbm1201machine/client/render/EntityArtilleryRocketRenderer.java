package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.entity.EntityArtilleryRocket;
import org.ffp.hbm1201machine.common.init.ModItems;

/**
 * Old {@code RenderArtilleryRocket}: the HIMARS modrocket ({@code RocketStandard}/{@code
 * RocketSingle}) from {@code turret_himars.obj}, textured with the pod's projectile sheet and
 * aligned to the rocket's velocity.
 */
public class EntityArtilleryRocketRenderer extends EntityRenderer<EntityArtilleryRocket> {

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/turrets/turret_himars.obj");
    private static final ResourceLocation[] TEXTURES = {
        tex("himars_standard"),
        tex("himars_single"),
        tex("himars_standard_he"),
        tex("himars_standard_wp"),
        tex("himars_standard_tb"),
        tex("himars_single_tb"),
        tex("himars_standard_mini_nuke"),
        tex("himars_standard_lava")
    };

    public EntityArtilleryRocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.3F;
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/projectiles/" + name + ".png");
    }

    @Override
    public void render(EntityArtilleryRocket entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int packedLight) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        Vec3 motion = entity.getDeltaMovement();
        float yaw = (float) Math.toDegrees(Math.atan2(motion.x, motion.z));
        float pitch = (float) Math.toDegrees(Math.atan2(motion.y,
            Math.sqrt(motion.x * motion.x + motion.z * motion.z)));
        int type = entity.podType();
        String part = ModItems.himarsAmount(type) == 1 ? "RocketSingle" : "RocketStandard";

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(pitch - 90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        model.renderShaded(part, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity))),
            packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityArtilleryRocket entity) {
        int type = entity.podType();
        return TEXTURES[type < 0 || type >= TEXTURES.length ? 0 : type];
    }
}
