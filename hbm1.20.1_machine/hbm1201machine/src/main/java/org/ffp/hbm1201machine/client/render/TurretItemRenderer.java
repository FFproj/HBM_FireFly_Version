package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Static 3D turret icon shared by the family: every part is drawn in its parked pose with the
 * old per-group textures. Instances are static singletons, one per turret model.
 */
public final class TurretItemRenderer extends BlockEntityWithoutLevelRenderer {

    /** One named OBJ group (from a specific model) and the sheet it samples. */
    private static final class Part {
        final ResourceLocation model;
        final String group;
        final ResourceLocation texture;

        Part(ResourceLocation model, String group, ResourceLocation texture) {
            this.model = model;
            this.group = group;
            this.texture = texture;
        }
    }

    private final List<Part> parts;
    private final float scale;
    private final float yOffset;

    public static final TurretItemRenderer CHEKHOV = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage")),
            new Part(model("turret_chekhov"), "Body", tex("chekhov")),
            new Part(model("turret_chekhov"), "Barrels", tex("chekhov_barrels"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer SENTRY = new TurretItemRenderer(
        List.of(
            new Part(model("turret_sentry"), "Base", tex("sentry")),
            new Part(model("turret_sentry"), "Pivot", tex("sentry")),
            new Part(model("turret_sentry"), "Body", tex("sentry")),
            new Part(model("turret_sentry"), "Drum", tex("sentry")),
            new Part(model("turret_sentry"), "BarrelL", tex("sentry")),
            new Part(model("turret_sentry"), "BarrelR", tex("sentry"))),
        0.45F, -0.35F);

    public static final TurretItemRenderer RICHARD = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage")),
            new Part(model("turret_richard"), "Launcher", tex("richard"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer HOWARD = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_howard"), "Carriage", tex("carriage_ciws")),
            new Part(model("turret_howard"), "Body", tex("howard")),
            new Part(model("turret_howard"), "BarrelsTop", tex("howard_barrels")),
            new Part(model("turret_howard"), "BarrelsBottom", tex("howard_barrels"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer MAXWELL = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_howard"), "Carriage", tex("carriage_ciws")),
            new Part(model("turret_microwave"), "Microwave", tex("maxwell"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer ARTY = new TurretItemRenderer(
        List.of(
            new Part(model("turret_arty"), "Base", tex("arty")),
            new Part(model("turret_arty"), "Carriage", tex("arty")),
            new Part(model("turret_arty"), "Cannon", tex("arty")),
            new Part(model("turret_arty"), "Barrel", tex("arty"))),
        0.25F, -0.5F);

    public static final TurretItemRenderer FRIENDLY = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base_friendly")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage_friendly")),
            new Part(model("turret_chekhov"), "Body", tex("chekhov")),
            new Part(model("turret_chekhov"), "Barrels", tex("chekhov_barrels"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer TAUON = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage")),
            new Part(model("turret_tauon"), "Cannon", tex("tauon")),
            new Part(model("turret_tauon"), "Rotor", tex("tauon"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer HIMARS = new TurretItemRenderer(
        List.of(
            new Part(model("turret_arty"), "Base", tex("arty")),
            new Part(model("turret_himars"), "Carriage", tex("himars")),
            new Part(model("turret_himars"), "Launcher", tex("himars")),
            new Part(model("turret_himars"), "Crane", tex("himars")),
            new Part(model("turret_himars"), "TubeStandard", podTex("himars_standard"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer JEREMY = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage")),
            new Part(model("turret_jeremy"), "Gun", tex("jeremy"))),
        0.3F, -0.4F);

    public static final TurretItemRenderer FRITZ = new TurretItemRenderer(
        List.of(
            new Part(model("turret_chekhov"), "Base", tex("base")),
            new Part(model("turret_chekhov"), "Carriage", tex("carriage")),
            new Part(model("turret_fritz"), "Gun", tex("fritz"))),
        0.3F, -0.4F);

    private TurretItemRenderer(List<Part> parts, float scale, float yOffset) {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels());
        this.parts = parts;
        this.scale = scale;
        this.yOffset = yOffset;
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation("hbm1201machine", "models/turrets/" + name + ".obj");
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/turrets/" + name + ".png");
    }

    private static ResourceLocation podTex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/projectiles/" + name + ".png");
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        pose.scale(this.scale, this.scale, this.scale);
        pose.translate(0.0D, this.yOffset, 0.0D);
        for (Part part : this.parts) {
            PanelObj obj = PanelObj.get(part.model);
            if (obj.isEmpty()) continue;
            obj.renderShaded(part.group, pose,
                buffers.getBuffer(RenderType.entityCutoutNoCull(part.texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F);
        }
        pose.popPose();
    }
}
