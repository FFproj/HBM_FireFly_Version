package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201nuclear.common.entity.FleijaCloudEntity;
import org.joml.Matrix4f;

/**
 * Old {@code RenderCloudFleija}, rebuilt on the shared static icosphere.
 *
 * <p>The old renderer scaled {@code sphere_new.obj} (radius 0.5) and drew:</p>
 * <ul>
 *   <li>an opaque cyan core {@code (0,1,1)} with
 *       {@code scale = clamp(ageScale * 1.2) * 2 * baseScale}, {@code baseScale = age * 2};</li>
 *   <li>three additive shells {@code (0, 0.125, 0.125)} at cumulative 1.05x;</li>
 *   <li>one additive grey shockwave sphere at {@code 5 * baseScale}, fading to black at half
 *       the entity lifetime.</li>
 * </ul>
 *
 * <p>This port keeps the formulas but costs at most three draw calls and 960 triangles per
 * frame: core + one accumulated shell (instead of three) while the core is visible, and the
 * shockwave while it has colour. Nothing is allocated per frame and there are no lightning
 * entities or sprites; the reduced-frequency sky flash and thunder live in the entity.</p>
 */
public class FleijaCloudRenderer extends EntityRenderer<FleijaCloudEntity> {

    private static final RenderType CORE_TYPE = NukeCloudRenderTypes.translucentColor();
    private static final RenderType SHELL_TYPE = NukeCloudRenderTypes.additiveColor();
    private static final RenderType SHOCK_TYPE = NukeCloudRenderTypes.additiveColor();

    public FleijaCloudRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(FleijaCloudEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        float age = entity.tickCount + partialTick;
        int maxAge = entity.maxAge();
        if (age <= 0.05F || maxAge <= 0) return;

        float coreRed = 0.0F;
        float coreGreen = 1.0F;
        float coreBlue = 1.0F;
        float shellRed = 0.0F;
        float shellGreen = 0.30F;
        float shellBlue = 0.30F;
        if (entity.rainbow()) {
            int coreColor = net.minecraft.util.Mth.hsvToRgb((age * 0.03F) % 1.0F, 0.75F, 1.0F);
            int shellColor = net.minecraft.util.Mth.hsvToRgb((age * 0.03F + 0.15F) % 1.0F,
                0.80F, 0.70F);
            coreRed = ((coreColor >> 16) & 0xFF) / 255.0F;
            coreGreen = ((coreColor >> 8) & 0xFF) / 255.0F;
            coreBlue = (coreColor & 0xFF) / 255.0F;
            shellRed = ((shellColor >> 16) & 0xFF) / 255.0F;
            shellGreen = ((shellColor >> 8) & 0xFF) / 255.0F;
            shellBlue = (shellColor & 0xFF) / 255.0F;
        }

        // Old RenderCloudFleija: baseScale = (age + partial) * 2, ageScale = baseScale / maxAge.
        float baseScale = age * 2.0F;
        float ageScale = baseScale / maxAge;

        // Core: s = ageScale * 1.2, then a hard five-times fade once s passes 1. Model radius
        // 0.5 means the visible radius is s * baseScale.
        float core = ageScale * 1.2F;
        if (core > 1.0F) core = Math.max(1.0F - (core - 1.0F) * 5.0F, 0.0F);
        float coreRadius = core * baseScale;

        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        double cameraDistance = camera.distanceTo(entity.position());

        if (coreRadius > 0.1F) {
            poseStack.pushPose();
            poseStack.scale(coreRadius, coreRadius, coreRadius);
            Matrix4f matrix = poseStack.last().pose();

            // Old core was opaque; with back-face culling a camera inside saw nothing. Skip the
            // core in that case so it cannot fill the screen.
            if (cameraDistance > coreRadius * 0.98D) {
                IcosphereMesh.emit(buffers.getBuffer(CORE_TYPE), matrix, 1.0F,
                    coreRed, coreGreen, coreBlue, 0.90F);
            }
            // Three 1.05x shells (0, 0.125, 0.125) collapse into one 1.08x pass at 0.30: same
            // accumulated teal/rainbow glow, a third of the overdraw.
            IcosphereMesh.emit(buffers.getBuffer(SHELL_TYPE), matrix, 1.08F,
                shellRed, shellGreen, shellBlue, 1.0F);
            poseStack.popPose();
        }

        // Shockwave: scale = 5 * baseScale on the 0.5-radius model, grey tint fading to black.
        float shockRadius = 5.0F * age;
        float tint = (1.0F - ageScale) * 0.75F;
        // Old culling hid the inside of the sphere; only draw it when the camera is outside.
        if (shockRadius > 0.5F && tint > 0.01F
            && cameraDistance > shockRadius * 0.98D) {
            poseStack.pushPose();
            poseStack.scale(shockRadius, shockRadius, shockRadius);
            IcosphereMesh.emit(buffers.getBuffer(SHOCK_TYPE), poseStack.last().pose(), 1.0F,
                tint, tint, tint, 1.0F);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FleijaCloudEntity entity) {
        // Unused (raw vertices), but never return null for other dispatcher paths.
        return new ResourceLocation("minecraft", "textures/particle/soul_fire_flame.png");
    }
}
