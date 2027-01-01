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
 * Port of the old {@code ParticleRocketFlame} and the reference 1.20.1 port's counterpart:
 * one particle is one whole flame/smoke cluster made of {@link #QUADS} soft quads, emitted from
 * a single particle object.
 *
 * <p>Why it exists: a dense plume made of separate vanilla particles costs one object, one tick,
 * one render call and one quad per visual puff. The reference port keeps the Soyuz exhaust smooth
 * by batching 10 quads into one particle with a pre-seeded gaussian cloud, a long life
 * ({@code 300..350} ticks) and a decaying downwash, so the trail stays dense while the particle
 * engine only tracks 1/10 of the objects.
 */
public class RocketFlameParticle extends BatchedParticle {

    private static final int QUADS = 10;

    private final int seed;
    private final float baseScale;
    private final float colorR;
    private final float colorG;
    private final float colorB;
    /** FLAME cools to grey after a quarter of its life; old ParticleContrail keeps its colour. */
    private final boolean colorFade;
    private final float[] tint = new float[QUADS];
    private final float[] sizeJitter = new float[QUADS];
    private final double[] gaussX = new double[QUADS];
    private final double[] gaussY = new double[QUADS];
    private final double[] gaussZ = new double[QUADS];

    protected RocketFlameParticle(ClientLevel level, double x, double y, double z,
                                  double xSpeed, double ySpeed, double zSpeed,
                                  float scale, SpriteSet sprites,
                                  int lifetimeMin, int lifetimeRand,
                                  float colorR, float colorG, float colorB,
                                  boolean colorFade) {
        super(level, x, y, z);
        this.baseScale = scale;
        this.lifetime = lifetimeMin + this.random.nextInt(lifetimeRand);
        this.colorR = colorR;
        this.colorG = colorG;
        this.colorB = colorB;
        this.colorFade = colorFade;
        this.hasPhysics = false;
        this.friction = 0.91F;
        this.quadSize = scale;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;

        this.seed = this.random.nextInt();
        Random seeded = new Random(this.seed);
        for (int i = 0; i < QUADS; i++) {
            this.tint[i] = seeded.nextFloat() * 0.3F;
            this.sizeJitter[i] = seeded.nextFloat() * 0.5F;
            this.gaussX[i] = seeded.nextGaussian();
            this.gaussY[i] = seeded.nextGaussian();
            this.gaussZ[i] = seeded.nextGaussian();
        }
        this.pickSprite(sprites);
    }

    @Override
    protected void renderQuads(VertexConsumer buffer, Quaternionf rotation,
                               float cx, float cy, float cz, float partialTick) {
        float ageRatio = Mth.clamp((this.age + partialTick) / (float) this.lifetime, 0.0F, 1.0F);
        // Old ParticleRocketFlame: hot orange during the first quarter, grey jitter afterwards.
        // Old ParticleContrail kept its preset colour for the full life.
        float colorFactor = this.colorFade
            ? 1.0F - Math.min(1.0F, ageRatio / 0.25F)
            : 1.0F;
        float alpha = 0.75F * Mth.sqrt(1.0F - ageRatio);
        // Old (4 * age)^1.5 + 1: the cloud spreads out as it cools.
        float spread = (float) (Math.pow(4.0F * ageRatio, 1.5D) + 1.0D) * this.baseScale;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);

        for (int i = 0; i < QUADS; i++) {
            float t = this.tint[i];
            float red = Mth.clamp(this.colorR * colorFactor + t, 0.0F, 1.0F);
            float green = Mth.clamp(this.colorG * colorFactor + t, 0.0F, 1.0F);
            float blue = Mth.clamp(this.colorB * colorFactor + t, 0.0F, 1.0F);
            float size = (0.1F + this.sizeJitter[i] + ageRatio * 2.0F) * this.baseScale;
            float ox = 0.25F * this.baseScale + (float) (this.gaussX[i] * 0.2D * spread);
            float oy = (float) (this.gaussY[i] * 0.5D * spread);
            float oz = 0.25F * this.baseScale + (float) (this.gaussZ[i] * 0.2D * spread);
            emitQuad(buffer, rotation, cx + ox, cy + oy, cz + oz, size,
                u0, u1, v0, v1, red, green, blue, alpha, light);
        }
    }

    @Override
    public String toString() {
        return "RocketFlameParticle[" + this.seed + "]";
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;
        private final int lifetimeMin;
        private final int lifetimeRand;
        private final float scale;
        private final float colorR;
        private final float colorG;
        private final float colorB;
        private final boolean colorFade;

        public Provider(SpriteSet sprites, int lifetimeMin, int lifetimeRand, float scale,
                        float colorR, float colorG, float colorB, boolean colorFade) {
            this.sprites = sprites;
            this.lifetimeMin = lifetimeMin;
            this.lifetimeRand = lifetimeRand;
            this.scale = scale;
            this.colorR = colorR;
            this.colorG = colorG;
            this.colorB = colorB;
            this.colorFade = colorFade;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            double jitter = (level.random.nextDouble() - 0.5D) * 0.25D;
            double jx = x + (level.random.nextDouble() * 2.0D - 1.0D) * jitter;
            double jy = y + (level.random.nextDouble() * 2.0D - 1.0D) * jitter;
            double jz = z + (level.random.nextDouble() * 2.0D - 1.0D) * jitter;
            return new RocketFlameParticle(level, jx, jy, jz,
                xSpeed, ySpeed, zSpeed, this.scale, this.sprites,
                this.lifetimeMin, this.lifetimeRand, this.colorR, this.colorG, this.colorB,
                this.colorFade);
        }
    }
}
