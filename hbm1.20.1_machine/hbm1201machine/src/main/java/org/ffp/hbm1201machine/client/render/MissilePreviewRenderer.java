package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.common.item.ItemCustomMissile;
import org.ffp.hbm1201machine.common.item.ItemMissilePart;
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code MissilePronter}: stacks thruster → fuselage (+fins) → warhead along +Y in the
 * part models' own units. Callers apply the world/GUI rotations.
 */
public final class MissilePreviewRenderer {

    private MissilePreviewRenderer() {
    }

    /**
     * Renders an assembled {@code missile_custom}, or a pre-built missile's old OBJ hull. Does
     * nothing when a custom missile has no fuselage.
     */
    public static void render(ItemStack missile, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        if (!(missile.getItem() instanceof ItemCustomMissile)
            && MissilePrebuiltVisuals.get(missile) != null) {
            MissilePrebuiltVisuals.render(missile, pose, buffers, light, overlay);
            return;
        }
        render(part(missile, ItemCustomMissile.WARHEAD),
            part(missile, ItemCustomMissile.FUSELAGE),
            part(missile, ItemCustomMissile.STABILITY),
            part(missile, ItemCustomMissile.THRUSTER), pose, buffers, light, overlay);
    }

    /** Renders whatever subset of the bench/launch slots is present. */
    public static void renderStacks(ItemStack warhead, ItemStack fuselage, ItemStack fins,
                                    ItemStack thruster, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay) {
        render(part(warhead), part(fuselage), part(fins), part(thruster),
            pose, buffers, light, overlay);
    }

    private static void render(@Nullable ItemMissilePart warhead,
                               @Nullable ItemMissilePart fuselage,
                               @Nullable ItemMissilePart fins,
                               @Nullable ItemMissilePart thruster,
                               PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float offset = 0.0F;
        if (thruster != null) {
            draw(thruster, pose, buffers, light, overlay);
            offset = MissilePartVisuals.height(thruster);
        }
        pose.pushPose();
        pose.translate(0.0D, offset, 0.0D);
        if (fuselage != null) {
            if (fins != null) draw(fins, pose, buffers, light, overlay);
            draw(fuselage, pose, buffers, light, overlay);
            pose.pushPose();
            pose.translate(0.0D, MissilePartVisuals.height(fuselage), 0.0D);
            if (warhead != null) draw(warhead, pose, buffers, light, overlay);
            pose.popPose();
        } else if (warhead != null) {
            draw(warhead, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    private static void draw(ItemMissilePart part, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        MissilePartVisuals.Visual visual = MissilePartVisuals.get(part);
        if (visual == null) return;
        PanelObj model = PanelObj.get(visual.model());
        if (model.isEmpty()) return;
        model.renderAllShaded(pose,
            buffers.getBuffer(RenderType.entityCutoutNoCull(visual.texture())),
            light, overlay);
    }

    /** Old {@code MissileMultipart.getHeight()}: thruster + fuselage + warhead, or a prebuilt hull. */
    public static float height(ItemStack missile) {
        if (!(missile.getItem() instanceof ItemCustomMissile)
            && MissilePrebuiltVisuals.get(missile) != null) {
            return MissilePrebuiltVisuals.height(missile);
        }
        return MissilePartVisuals.height(part(missile, ItemCustomMissile.THRUSTER))
            + MissilePartVisuals.height(part(missile, ItemCustomMissile.FUSELAGE))
            + MissilePartVisuals.height(part(missile, ItemCustomMissile.WARHEAD));
    }

    /** Old {@code MissileMultipart.getHeight()} for loose slot stacks. */
    public static float height(ItemStack warhead, ItemStack fuselage, ItemStack thruster) {
        return MissilePartVisuals.height(part(warhead))
            + MissilePartVisuals.height(part(fuselage))
            + MissilePartVisuals.height(part(thruster));
    }

    @Nullable
    private static ItemMissilePart part(ItemStack stack, String key) {
        if (stack == null || stack.isEmpty()) return null;
        return ItemCustomMissile.part(stack, key);
    }

    @Nullable
    private static ItemMissilePart part(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return stack.getItem() instanceof ItemMissilePart part ? part : null;
    }
}
