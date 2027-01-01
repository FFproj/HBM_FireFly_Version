package org.ffp.hbm1201nuclear.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Port of the old {@code ParticleRadiationFog} ({@code type=radFog}), the haze the chunk radiation
 * handler sends for chunks above {@code fogRad}.
 *
 * <p>Old render: 25 quads scattered in a 2.5-block gaussian cloud, each with a random size up to
 * {@code particleScale} (7.5), tinted {@code (0.85, 0.9, 0.5)} with {@code alpha =
 * sin(age * PI / 400) * 0.125}, depth write off, full bright. The offsets are laid out from a
 * {@code new Random(50)} each frame, so the cloud shape is stable per particle.</p>
 */
public class RadiationFogParticle extends TextureSheetParticle {

    private static final int QUADS = 25;
    private static final float MAX_SIZE = 7.5F;
    private static final float ALPHA_MAX = 0.125F;
    /** Old {@code maxAge = 100 + rand(40)} but forced up to 400 inside {@code onUpdate}. */
    private static final int LIFETIME_BASE = 400;

    protected RadiationFogParticle(ClientLevel level, double x, double y, double z,
                                   SpriteSet sprites) {
        super(level, x, y, z);
        this.lifetime = LIFETIME_BASE + this.random.nextInt(40);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.96F;
        this.setColor(0.85F, 0.9F, 0.5F);
        this.setAlpha(ALPHA_MAX);
        this.pickSprite(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x());
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y());
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z());

        float alpha = (float) (Math.sin(this.age * Math.PI / 400.0D) * ALPHA_MAX);
        if (alpha < 0.0F) alpha = 0.0F;

        // Deterministic cloud layout, like the old renderer's new Random(50) per frame.
        RandomSource rand = RandomSource.create(50L);
        Quaternionf rotation = camera.rotation();
        Vector3f corner = new Vector3f();
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();

        for (int i = 0; i < QUADS; i++) {
            float dx = (float) ((rand.nextGaussian() - 1.0D) * 2.5D);
            float dy = (float) ((rand.nextGaussian() - 1.0D) * 0.15D);
            float dz = (float) ((rand.nextGaussian() - 1.0D) * 2.5D);
            float size = rand.nextFloat() * MAX_SIZE;

            float cx = px + dx + (float) (rand.nextGaussian() * 0.5D);
            float cy = py + dy + (float) (rand.nextGaussian() * 0.5D);
            float cz = pz + dz + (float) (rand.nextGaussian() * 0.5D);

            // Camera-facing quad, size is the half-width (old renderer scale semantics).
            emitCorner(buffer, corner, rotation, cx, cy, cz, size, -1, -1, u1, v1, alpha);
            emitCorner(buffer, corner, rotation, cx, cy, cz, size, -1, 1, u1, v0, alpha);
            emitCorner(buffer, corner, rotation, cx, cy, cz, size, 1, 1, u0, v0, alpha);
            emitCorner(buffer, corner, rotation, cx, cy, cz, size, 1, -1, u0, v1, alpha);
        }
    }

    private void emitCorner(VertexConsumer buffer, Vector3f corner, Quaternionf rotation,
                            float cx, float cy, float cz, float size,
                            float ex, float ey, float u, float v, float alpha) {
        corner.set(ex, ey, 0.0F).rotate(rotation).mul(size);
        buffer.vertex(cx + corner.x(), cy + corner.y(), cz + corner.z())
            .uv(u, v)
            .color(this.rCol, this.gCol, this.bCol, alpha)
            .uv2(0x00F000F0) // old setBrightness(240)
            .endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new RadiationFogParticle(level, x, y, z, sprites);
        }
    }
}
