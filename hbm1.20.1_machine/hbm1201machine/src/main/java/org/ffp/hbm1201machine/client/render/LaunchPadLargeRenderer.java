package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.block.LaunchPadLargeBlock;
import org.ffp.hbm1201machine.common.blockentity.LaunchPadLargeBlockEntity;
import org.ffp.hbm1201machine.common.item.ItemMissile.MissileFormFactor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Old {@code RenderLaunchPadLarge}: the static 9x9 deck ({@code Pad}) plus the per-form-factor
 * erector assembly. The arm rotates around a pivot at {@code (0, offsetY, -offsetX)} and the
 * lift slides along the rotated arm axis; the loaded missile is carried by the transform while
 * it is still being loaded and drawn statically once {@code erected}.
 *
 * <p>Parts and offsets are transcribed from 1.0.27. The group names are the OBJ's {@code o}
 * names; the OBJ has no materials, so all parts are drawn through {@link PanelObj} with the
 * hand-bound texture.</p>
 */
public class LaunchPadLargeRenderer implements BlockEntityRenderer<LaunchPadLargeBlockEntity> {

    private static final Logger LOGGER = LoggerFactory.getLogger("hbm1201machine/launchpad_large");

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/machines/launch_pad_erector.obj");
    private static final ResourceLocation PAD_TEXTURE = tex("pad");
    private static final ResourceLocation ABM_TEXTURE = tex("erector_abm");
    private static final ResourceLocation MICRO_TEXTURE = tex("erector_micro");
    private static final ResourceLocation V2_TEXTURE = tex("erector_v2");
    private static final ResourceLocation STRONG_TEXTURE = tex("erector_strong");
    private static final ResourceLocation HUGE_TEXTURE = tex("erector_huge");
    private static final ResourceLocation ATLAS_TEXTURE = tex("erector_atlas");

    /** One form factor's four groups, pivot offset and texture. */
    private record Rig(String pad, String erector, String pivot, String rope,
                       double offsetX, double offsetY, ResourceLocation texture) {
    }

    public LaunchPadLargeRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("hbm1201machine",
            "textures/models/launchpad/" + name + ".png");
    }

    @Override
    public void render(LaunchPadLargeBlockEntity pad, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        // The deck is an invisible block; the dispatcher's light for it is 0, so sample the air
        // cell above the core (same fix as the launch table / small pad).
        int light = pad.getLevel() == null ? packedLight
            : LevelRenderer.getLightColor(pad.getLevel(), pad.getBlockPos().above());

        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        Direction facing = pad.getBlockState().getValue(LaunchPadLargeBlock.FACING);
        pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
            case NORTH -> 90.0F;
            case SOUTH -> 270.0F;
            case EAST -> 0.0F;
            case WEST -> 180.0F;
            default -> 0.0F;
        }));

        renderGroup(model, "Pad", PAD_TEXTURE, pose, buffers, light, packedOverlay);

        int formFactor = pad.formFactor();
        if (formFactor < 0 || formFactor >= MissileFormFactor.values().length) {
            pose.popPose();
            return;
        }
        Rig rig = rig(formFactor);
        if (rig == null) {
            pose.popPose();
            return;
        }

        float erectorAngle = pad.interpolatedErector(partialTick);
        float erectorLift = pad.interpolatedLift(partialTick);
        ItemStack missile = pad.renderMissile();
        boolean hasMissile = !missile.isEmpty();
        boolean erected = pad.isErected();

        renderGroup(model, rig.pad(), rig.texture(), pose, buffers, light, packedOverlay);
        if (hasMissile && erected) {
            // The tether only exists while a deployed missile sits on the deck.
            renderGroup(model, rig.rope(), rig.texture(), pose, buffers, light, packedOverlay);
        }

        pose.pushPose();
        pose.translate(0.0D, rig.offsetY(), -rig.offsetX());
        pose.mulPose(Axis.XP.rotationDegrees(-erectorAngle));
        pose.translate(0.0D, -rig.offsetY(), rig.offsetX());
        renderGroup(model, rig.pivot(), rig.texture(), pose, buffers, light, packedOverlay);
        pose.translate(0.0D, erectorLift, 0.0D);
        renderGroup(model, rig.erector(), rig.texture(), pose, buffers, light, packedOverlay);

        if (erected) {
            // Deployed: drop the arm transform so the missile stands on the deck at y+2.
            pose.popPose();
            pose.pushPose();
        }
        if (hasMissile && (erected || pad.isReadyToLoad())) {
            pose.pushPose();
            pose.translate(0.0D, 2.0D, 0.0D);
            MissilePreviewRenderer.render(missile, pose, buffers, light, packedOverlay);
            pose.popPose();
        }
        pose.popPose();
        pose.popPose();
    }

    private static void renderGroup(PanelObj model, String group, ResourceLocation texture,
                                    PoseStack pose, MultiBufferSource buffers, int light,
                                    int overlay) {
        model.renderShaded(group, pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay,
            1.0F, 1.0F, 1.0F);
    }

    private static Rig rig(int formFactor) {
        return switch (MissileFormFactor.values()[formFactor]) {
            case ABM -> new Rig("ABM_Pad", "ABM_Erector", "ABM_Pivot", "ABM_Rope",
                1.5D, 1.25D, ABM_TEXTURE);
            case MICRO -> new Rig("Micro_Pad", "Micro_Erector", "Micro_Pivot", "Micro_Rope",
                1.5D, 1.25D, MICRO_TEXTURE);
            case V2 -> new Rig("V2_Pad", "V2_Erector", "V2_Pivot", "V2_Rope",
                1.75D, 1.25D, V2_TEXTURE);
            case STRONG -> new Rig("Strong_Pad", "Strong_Erector", "Strong_Pivot",
                "Strong_Rope", 3.0D, 1.5D, STRONG_TEXTURE);
            case HUGE -> new Rig("Huge_Pad", "Huge_Erector", "Huge_Pivot", "Huge_Rope",
                3.0D, 1.5D, HUGE_TEXTURE);
            case ATLAS -> new Rig("Atlas_Pad", "Atlas_Erector", "Atlas_Pivot", "Atlas_Rope",
                4.0D, 1.5D, ATLAS_TEXTURE);
            case OTHER -> new Rig("ABM_Pad", "ABM_Erector", "ABM_Pivot", "ABM_Rope",
                1.5D, 1.25D, ABM_TEXTURE);
        };
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static void validate() {
        try {
            if (PanelObj.get(MODEL).isEmpty()) {
                LOGGER.warn("[launch-pad-large] missing OBJ {}", MODEL);
            }
            for (ResourceLocation texture : new ResourceLocation[]{
                PAD_TEXTURE, ABM_TEXTURE, MICRO_TEXTURE, V2_TEXTURE, STRONG_TEXTURE,
                HUGE_TEXTURE, ATLAS_TEXTURE}) {
                if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
                    LOGGER.warn("[launch-pad-large] missing texture {}", texture);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("[launch-pad-large] validation failed: {}", e.toString());
        }
    }
}
