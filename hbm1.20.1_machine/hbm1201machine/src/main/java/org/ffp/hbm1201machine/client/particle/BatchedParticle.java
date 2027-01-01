package org.ffp.hbm1201machine.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Base for the reference-port batched particles: one particle object emits several camera-facing
 * quads in a single {@code render} call, on a fullbright layer that does not write depth.
 *
 * <p>The reference port uses the same scheme for {@code ParticleRocketFlame} (10 quads),
 * {@code ParticleContrail} (6) and {@code ParticleSmokePlume} (6).
 */
public abstract class BatchedParticle extends TextureSheetParticle {

    /**
     * Reference {@code FaintParticleLayers.TRANSLUCENT}: particle shader + particle atlas, no
     * depth writes, so overlapping quads of one plume blend instead of z-fighting.
     */
    private static final ParticleRenderType TRANSLUCENT_NO_DEPTH = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textureManager) {
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(false);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "HBM_BATCHED_PARTICLE";
        }
    };

    /** Reused for every vertex; particles render on the render thread only. */
    private final Vector3f scratch = new Vector3f();

    protected BatchedParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return TRANSLUCENT_NO_DEPTH;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    /** Batched quads drift well outside the particle origin; vanilla culling would pop them. */
    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x);
        float cy = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y);
        float cz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z);
        this.renderQuads(buffer, camera.rotation(), cx, cy, cz, partialTick);
    }

    /**
     * @param cx,cy,cz particle position relative to the camera
     * @param rotation camera rotation for camera-facing quads
     */
    protected abstract void renderQuads(VertexConsumer buffer, Quaternionf rotation,
                                        float cx, float cy, float cz, float partialTick);

    protected final void emitQuad(VertexConsumer buffer, Quaternionf rotation,
                                  float x, float y, float z, float size,
                                  float u0, float u1, float v0, float v1,
                                  float red, float green, float blue, float alpha, int light) {
        vertex(buffer, rotation, x, y, z, -size, -size, u1, v1, red, green, blue, alpha, light);
        vertex(buffer, rotation, x, y, z, -size, size, u1, v0, red, green, blue, alpha, light);
        vertex(buffer, rotation, x, y, z, size, size, u0, v0, red, green, blue, alpha, light);
        vertex(buffer, rotation, x, y, z, size, -size, u0, v1, red, green, blue, alpha, light);
    }

    private void vertex(VertexConsumer buffer, Quaternionf rotation,
                        float x, float y, float z, float localX, float localY,
                        float u, float v, float red, float green, float blue,
                        float alpha, int light) {
        this.scratch.set(localX, localY, 0.0F).rotate(rotation).add(x, y, z);
        buffer.vertex(this.scratch.x, this.scratch.y, this.scratch.z)
            .uv(u, v)
            .color(red, green, blue, alpha)
            .uv2(light)
            .endVertex();
    }
}
