package org.ffp.hbm1201nuclear.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.common.init.ModSounds;
import org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Old {@code ParticleMukeFlash} / {@code ParticleMukeCloud} / {@code ParticleMukeWave}: 194
 * animated {@code explosion.png} sprites (5×5 frame sheet), one additive {@code shockwave.png}
 * quad and 24 additive {@code flare.png} quads.
 *
 * <p>Everything is one or two draw calls on the same unlit {@code position_color_tex} path used by
 * the full Torex cloud; the cost is a few hundred quads instead of tens of thousands.</p>
 */
public class NukeMukeRenderer extends EntityRenderer<NukeMukeEntity> {

    private static final ResourceLocation SPRITE =
        new ResourceLocation("hbm1201nuclear", "textures/particle/explosion.png");
    private static final ResourceLocation WAVE =
        new ResourceLocation("hbm1201nuclear", "textures/particle/shockwave.png");
    private static final ResourceLocation FLASH =
        new ResourceLocation("hbm1201nuclear", "textures/particle/flare.png");

    private static final RenderType SPRITE_TYPE = NukeCloudRenderTypes.cloud(SPRITE);
    private static final RenderType WAVE_TYPE = NukeCloudRenderTypes.additive(WAVE);
    private static final RenderType FLASH_TYPE = NukeCloudRenderTypes.additive(FLASH);

    private final List<NukeMukeEntity.Puff> sorted = new ArrayList<>();
    private final float[] view = new float[3];
    private final float[] cornerScratch = new float[3];

    public NukeMukeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NukeMukeEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);

        playEffects(entity);

        Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
        // The pose is the camera rotation plus the entity translation: transform each centre once
        // into view space, then emit camera-facing corners on the view X/Y axes.
        Matrix4f matrix = poseStack.last().pose();
        float scale = entity.getEffectScale();
        float size = 3.0F * scale;

        // --- 194 explosion sprites, far to near ----------------------------------
        this.sorted.clear();
        this.sorted.addAll(entity.puffs);
        this.sorted.sort(Comparator.comparingDouble((NukeMukeEntity.Puff puff) ->
            distanceSqr(puff, camera)).reversed());

        VertexConsumer sprites = buffers.getBuffer(SPRITE_TYPE);
        for (NukeMukeEntity.Puff puff : this.sorted) {
            double x = puff.prevX + (puff.posX - puff.prevX) * partialTick;
            double y = puff.prevY + (puff.posY - puff.prevY) * partialTick;
            double z = puff.prevZ + (puff.posZ - puff.prevZ) * partialTick;

            int frame = puff.frame();
            float uMin = (frame % 5) / 5.0F;
            float vMin = (frame / 5) / 5.0F;
            float uMax = uMin + 0.2F;
            float vMax = vMin + 0.2F;

            transform(matrix, (float) x - (float) entity.getX(),
                (float) y - (float) entity.getY(), (float) z - (float) entity.getZ(), view);
            emitSprite(sprites, view[0], view[1], view[2], size, uMin, uMax, vMin, vMax);
        }

        // --- ground shockwave, 25 ticks -----------------------------------------
        if (entity.tickCount <= NukeMukeEntity.WAVE_AGE) {
            float age = entity.tickCount + partialTick;
            float alpha = 1.0F - age / (float) NukeMukeEntity.WAVE_AGE;
            if (alpha > 0.0F) {
                float waveScale = (float) ((1.0D - Math.exp(-age * 0.125D))
                    * 45.0D * scale);
                VertexConsumer wave = buffers.getBuffer(WAVE_TYPE);
                emitHorizontalQuad(wave, matrix, waveScale, 1.0F, 1.0F, 1.0F, alpha);
            }
        }

        // --- flare, first 20 ticks ----------------------------------------------
        if (entity.tickCount < 20) {
            float age = Math.min(entity.tickCount + partialTick, 20.0F);
            float alpha = 1.0F - age / 20.0F;
            float flashScale = age * 3.0F + 1.0F;
            VertexConsumer flash = buffers.getBuffer(FLASH_TYPE);
            for (int i = 0; i < 24; i++) {
                RandomSource random = RandomSource.create(i * 31L + 1L);
                float ox = (float) (random.nextDouble() * 15.0D - 7.5D);
                float oy = (float) (random.nextDouble() * 7.5D - 3.75D);
                float oz = (float) (random.nextDouble() * 15.0D - 7.5D);
                transform(matrix, ox, oy, oz, view);
                emitQuad(flash, view[0], view[1], view[2], flashScale,
                    1.0F, 0.9F, 0.75F, alpha);
            }
        }
    }

    /** Old {@code ParticleMukeFlash}: boom sound once, then one hurt-camera shake. */
    private static void playEffects(NukeMukeEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        if (!entity.didPlaySound) {
            if (minecraft.player.distanceToSqr(entity.getX(), entity.getY(), entity.getZ())
                < 128.0D * 128.0D) {
                minecraft.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                    ModSounds.NUCLEAR_EXPLOSION.get(), SoundSource.BLOCKS,
                    10_000.0F, 1.0F, false);
                entity.didPlaySound = true;
            }
        }
        if (entity.didPlaySound && !entity.didShake) {
            entity.didShake = true;
            minecraft.player.hurtTime = 15;
            minecraft.player.hurtDuration = 15;
        }
    }

    private static double distanceSqr(NukeMukeEntity.Puff puff, Vec3 camera) {
        double dx = puff.posX - camera.x;
        double dy = puff.posY - camera.y;
        double dz = puff.posZ - camera.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** One 4x4 transform per effect centre, no per-vertex allocation or matrix multiply. */
    private static void transform(Matrix4f matrix, float x, float y, float z, float[] out) {
        out[0] = matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30();
        out[1] = matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31();
        out[2] = matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32();
    }

    /** Camera-facing sprite in view space (the camera basis is the view X/Y axes). */
    private static void emitSprite(VertexConsumer buffer, float cx, float cy, float cz,
                                   float scale, float uMin, float uMax, float vMin, float vMax) {
        vertex(buffer, cx - scale, cy - scale, cz, uMax, vMax);
        vertex(buffer, cx - scale, cy + scale, cz, uMax, vMin);
        vertex(buffer, cx + scale, cy + scale, cz, uMin, vMin);
        vertex(buffer, cx + scale, cy - scale, cz, uMin, vMax);
    }

    private static void emitQuad(VertexConsumer buffer, float cx, float cy, float cz,
                                 float scale, float red, float green, float blue, float alpha) {
        vertex(buffer, cx - scale, cy - scale, cz, 1.0F, 1.0F, red, green, blue, alpha);
        vertex(buffer, cx - scale, cy + scale, cz, 1.0F, 0.0F, red, green, blue, alpha);
        vertex(buffer, cx + scale, cy + scale, cz, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(buffer, cx + scale, cy - scale, cz, 0.0F, 1.0F, red, green, blue, alpha);
    }

    /**
     * Flat horizontal quad, old {@code ParticleMukeWave}. Unlike the billboards its corners are in
     * world axes, so each corner is transformed by the pose.
     */
    private void emitHorizontalQuad(VertexConsumer buffer, Matrix4f matrix, float scale,
                                    float red, float green, float blue, float alpha) {
        verticalCorner(buffer, matrix, -scale, -0.25F, -scale, 1.0F, 1.0F,
            red, green, blue, alpha);
        verticalCorner(buffer, matrix, -scale, -0.25F, scale, 1.0F, 0.0F,
            red, green, blue, alpha);
        verticalCorner(buffer, matrix, scale, -0.25F, scale, 0.0F, 0.0F,
            red, green, blue, alpha);
        verticalCorner(buffer, matrix, scale, -0.25F, -scale, 0.0F, 1.0F,
            red, green, blue, alpha);
    }

    private void verticalCorner(VertexConsumer buffer, Matrix4f matrix,
                                float x, float y, float z, float u, float v,
                                float red, float green, float blue, float alpha) {
        transform(matrix, x, y, z, this.cornerScratch);
        vertex(buffer, this.cornerScratch[0], this.cornerScratch[1], this.cornerScratch[2],
            u, v, red, green, blue, alpha);
    }

    private static void vertex(VertexConsumer buffer, float x, float y, float z,
                               float u, float v) {
        buffer.vertex(x, y, z).color(1.0F, 1.0F, 1.0F, 1.0F).uv(u, v).endVertex();
    }

    private static void vertex(VertexConsumer buffer, float x, float y, float z,
                               float u, float v,
                               float red, float green, float blue, float alpha) {
        buffer.vertex(x, y, z).color(red, green, blue, alpha).uv(u, v).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(NukeMukeEntity entity) {
        return SPRITE;
    }
}
