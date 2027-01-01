package org.ffp.hbm1201machine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.render.MachineRenderState;
import com.fireflytech.core.client.render.api.AnimationContext;
import com.fireflytech.core.client.render.api.AnimationController;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Danger diamond of the storage tank family, ported from the old {@code DiamondPronter}.
 *
 * <p>The old renderers drew it on the shell of the fluid tank (2 faces), the barrels (4 faces) and
 * the BAT9000 (4 faces) whenever the tank held fluid: a diamond background plus the fluid's poison,
 * flammability and reactivity levels and its {@code EnumSymbol}. Levels and symbols come from
 * {@link FluidHazardData} (generated from the old fluid table).
 *
 * <p>Placements are the old renderer transforms converted to model space (the ported OBJs already
 * carry the old {@code glTranslated(+0.5)} offset). The descriptor attaches this controller to the
 * {@code Labels} group of each machine; that group is only an anchor — nothing is drawn from it.
 */
public final class FluidHazardLabelsController implements AnimationController {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Hbm1201machine.MODID,
        "textures/models/misc/danger_diamond.png");
    private static final float SHEET = 1.0F / 256.0F;
    /** Old DiamondPronter scale factor for its 139-unit layout. */
    private static final float S = 1.0F / 139.0F;
    private static final float ICON_HALF_HEIGHT = 14.0F * S;
    private static final float ICON_HALF_WIDTH = 10.0F * S;
    private static final float ICON_OFFSET = 33.0F * S;
    private static final float SYMBOL_HALF = 59.0F / 2.0F * S;

    private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();

    private record Label(float x, float y, float z, float yaw, float scale) {}

    private static final Map<String, List<Label>> PLACEMENTS = new ConcurrentHashMap<>();

    static {
        // RenderFluidTank: translated(-0.25, 0.5, -1.501) rotY 90 and (0.25, 0.5, 1.501) rotY -90,
        // scale 0.375, in the old model frame (+0.5 offset already baked into this port's OBJ).
        PLACEMENTS.put("machine_fluidtank", List.of(
            new Label(0.25F, 0.5F, -1.001F, 90.0F, 0.375F),
            new Label(0.75F, 0.5F, 2.001F, -90.0F, 0.375F)));
        // RenderFluidBarrel: (0.4, 0.30, -0.24) scaled 0.25, repeated every 90 degrees.
        List<Label> barrels = around(0.4F, -0.24F, 0.80F, 0.0F, 0.25F);
        for (String barrel : List.of("barrel_plastic", "barrel_corroded", "barrel_iron",
            "barrel_steel", "barrel_tcalloy", "barrel_antimatter")) {
            PLACEMENTS.put(barrel, barrels);
        }
        // RenderBAT9000: (2.5, 2.25, 0) scaled 0.75, starting at 45 degrees.
        PLACEMENTS.put("machine_bat9000", around(2.5F, 0.0F, 2.25F, 45.0F, 0.75F));
    }

    /** Four labels around the block centre (0.5, y, 0.5), offset (ox, oz) rotated by yaw+90*i. */
    private static List<Label> around(float ox, float oz, float y, float startYaw, float scale) {
        Label[] labels = new Label[4];
        for (int i = 0; i < 4; i++) {
            float yaw = startYaw + 90.0F * i;
            double theta = Math.toRadians(yaw);
            double x = ox * Math.cos(theta) + oz * Math.sin(theta);
            double z = -ox * Math.sin(theta) + oz * Math.cos(theta);
            labels[i] = new Label((float) (0.5D + x), y, (float) (0.5D + z), yaw, scale);
        }
        return List.of(labels);
    }

    @Override
    public void render(AnimationContext context) {
        MachineRenderState state = context.state();
        FluidHazardData.Hazard hazard = hazardFor(state);
        if (hazard == null) return;
        String machine = BuiltInRegistries.BLOCK.getKey(context.blockEntity().getBlockState()
            .getBlock()).getPath();
        List<Label> labels = PLACEMENTS.get(machine);
        if (labels == null) return;

        VertexConsumer out = context.buffers().getBuffer(TYPES.computeIfAbsent(TEXTURE,
            RenderType::entityCutoutNoCull));
        PoseStack pose = context.pose();
        pose.pushPose();
        // The old renderer rotated by the block metadata before drawing; the group geometry here is
        // pre-rotated, so the labels have to be rotated around the block centre the same way.
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-context.yRotation()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        try {
            for (Label label : labels) {
                pose.pushPose();
                try {
                    pose.translate(label.x(), label.y(), label.z());
                    pose.mulPose(Axis.YP.rotationDegrees(label.yaw()));
                    pose.scale(label.scale(), label.scale(), label.scale());
                    PoseStack.Pose entry = pose.last();
                    background(out, entry);
                    icon(out, entry, hazard.poison(), 0.0F, ICON_OFFSET);
                    icon(out, entry, hazard.flammability(), ICON_OFFSET, 0.0F);
                    icon(out, entry, hazard.reactivity(), 0.0F, -ICON_OFFSET);
                    symbol(out, entry, hazard);
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            pose.popPose();
        }
    }

    @Nullable
    private static FluidHazardData.Hazard hazardFor(MachineRenderState state) {
        ResourceLocation fluidType = state.fluidType();
        if (fluidType == null) return null;
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(fluidType);
        return fluid == null ? null : FluidHazardData.of(fluid);
    }

    // ------------------------------------------------------------------------ quads

    private static void background(VertexConsumer out, PoseStack.Pose pose) {
        // Old quad order: (top,-z), (top,+z), (bottom,+z), (bottom,-z), u decreasing with +z.
        quad(out, pose, new float[][]{{0.5F, -0.5F}, {0.5F, 0.5F}, {-0.5F, 0.5F}, {-0.5F, -0.5F}},
            new float[][]{{144, 45}, {5, 45}, {5, 184}, {144, 184}});
    }

    private static void icon(VertexConsumer out, PoseStack.Pose pose, int level,
                             float offsetY, float offsetZ) {
        if (level < 0 || level >= 6) return;
        int x = level == 0 ? 125 : 5 + (level - 1) * 24;
        int y = 5;
        float y0 = offsetY + ICON_HALF_HEIGHT;
        float y1 = offsetY - ICON_HALF_HEIGHT;
        float z0 = offsetZ - ICON_HALF_WIDTH;
        float z1 = offsetZ + ICON_HALF_WIDTH;
        quad(out, pose, new float[][]{{y0, z0}, {y0, z1}, {y1, z1}, {y1, z0}},
            new float[][]{{x + 20, y}, {x, y}, {x, y + 28}, {x + 20, y + 28}});
    }

    private static void symbol(VertexConsumer out, PoseStack.Pose pose,
                               FluidHazardData.Hazard hazard) {
        if (hazard.symbolX() == 0 && hazard.symbolY() == 0) return;
        float y0 = -ICON_OFFSET + SYMBOL_HALF;
        float y1 = -ICON_OFFSET - SYMBOL_HALF;
        float z0 = -SYMBOL_HALF;
        float z1 = SYMBOL_HALF;
        quad(out, pose, new float[][]{{y0, z0}, {y0, z1}, {y1, z1}, {y1, z0}},
            new float[][]{{hazard.symbolX() + 59, hazard.symbolY()},
                {hazard.symbolX(), hazard.symbolY()},
                {hazard.symbolX(), hazard.symbolY() + 59},
                {hazard.symbolX() + 59, hazard.symbolY() + 59}});
    }

    /** One quad in the x=0 plane, corners given as (y, z) in the label's local frame. */
    private static void quad(VertexConsumer out, PoseStack.Pose pose, float[][] yz, float[][] uv) {
        for (int i = 0; i < 4; i++) {
            out.vertex(pose.pose(), 0.01F, yz[i][0], yz[i][1])
                .color(255, 255, 255, 255)
                .uv(uv[i][0] * SHEET, uv[i][1] * SHEET)
                .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 1.0F, 0.0F, 0.0F)
                .endVertex();
        }
    }
}
