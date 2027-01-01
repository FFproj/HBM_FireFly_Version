package org.ffp.hbm1201machine.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import java.util.Random;

/**
 * Port of the old {@code ParticleSmokePlume}: one particle is one whole smoke cloud made of six
 * soft quads. The old 1.20.1 port was a single growing quad, which looked thin next to the Soyuz
 * launch; the reference 1.20.1 port batches six quads into each particle so the pad cloud stays
 * dense while the particle engine tracks 1/6 of the objects.
 *
 * <p>Reference numbers: 80 + rand(20) tick life, grey {@code 0.1..0.85} per quad, plume scale
 * {@code 0.25 -> 2.25}, alpha {@code 1 - age/life}, friction 0.925 and an upward lift equal to the
 * scale growth.
 */
public class SoyuzSmokeParticle extends BatchedParticle {

    private static final int QUADS = 6;

    private final float[] grey = new float[QUADS];
    private final double[] gaussX = new double[QUADS];
    private final double[] gaussY = new double[QUADS];
    private final double[] gaussZ = new double[QUADS];
    private float plumeScale = 0.25F;

    protected SoyuzSmokeParticle(ClientLevel level, double x, double y, double z,
                                 double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        this.lifetime = 80 + this.random.nextInt(20);
        this.hasPhysics = false;
        this.friction = 0.925F;
        this.quadSize = this.plumeScale;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;

        Random seeded = new Random(this.random.nextLong());
        for (int i = 0; i < QUADS; i++) {
            this.grey[i] = seeded.nextFloat() * 0.75F + 0.1F;
            this.gaussX[i] = seeded.nextGaussian();
            this.gaussY[i] = seeded.nextGaussian();
            this.gaussZ[i] = seeded.nextGaussian();
        }
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        float oldScale = this.plumeScale;
        this.plumeScale = 0.25F + (this.age / (float) this.lifetime) * 2.0F;
        // Old ParticleSmokePlume lifts by the scale growth before moving.
        this.yd += this.plumeScale - oldScale;
        super.tick();
    }

    @Override
    protected void renderQuads(VertexConsumer buffer, Quaternionf rotation,
                               float cx, float cy, float cz, float partialTick) {
        float ageRatio = Mth.clamp((this.age + partialTick) / (float) this.lifetime, 0.0F, 1.0F);
        float fadeHere = 1.0F - ageRatio;
        float scale = 0.25F + ageRatio * 2.0F;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);

        for (int i = 0; i < QUADS; i++) {
            float grey = this.grey[i];
            float ox = (float) (this.gaussX[i] * 0.5D * scale);
            float oy = (float) (this.gaussY[i] * 0.5D * scale);
            float oz = (float) (this.gaussZ[i] * 0.5D * scale);
            emitQuad(buffer, rotation, cx + ox, cy + oy, cz + oz, scale,
                u0, u1, v0, v1, grey, grey, grey, fadeHere, light);
        }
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
            return new SoyuzSmokeParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
