package org.ffp.hbm1201machine.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Port of the old {@code ParticleCoolingTower} (effect {@code type=tower}): a single long-lived
 * quad that slowly rises, drifts with the wind, grows and fades out.
 *
 * <p>The old renderer used the raw scale as the billboard half-width, whereas 1.20's
 * {@code quadSize} is the full width — hence the factor 2. Alpha starts at 0.25 and reaches 0 at
 * the end of life; the sprite is tinted gray ({@code 0x404040} in the old chimney code).
 */
public class ChimneyPlumeParticle extends TextureSheetParticle {

    private static final float ALPHA = 0.25F;
    private static final float WIND_X = 0.02F;
    private static final float WIND_Z = -0.01F;
    private static final float STRAFE = 0.075F;

    private final float baseScale;
    private final float maxScale;
    private final float lift;

    protected ChimneyPlumeParticle(ClientLevel level, double x, double y, double z,
                                   double xSpeed, double ySpeed, double zSpeed,
                                   SpriteSet sprites, float baseScale, float maxScale, float lift) {
        // The old plume starts at rest; the 7-arg constructor would add random velocity spread.
        super(level, x, y, z);
        this.baseScale = baseScale;
        this.maxScale = maxScale;
        this.lift = lift;
        this.lifetime = 250 + this.random.nextInt(50);
        this.hasPhysics = false;
        this.friction = 0.925F;
        this.quadSize = 2.0F * scaleAt(0.0F);
        this.setColor(0.25F, 0.25F, 0.25F);
        this.setAlpha(ALPHA);
        this.pickSprite(sprites);
    }

    /** Old {@code baseScale + (maxScale * age - baseScale)^2}. */
    private float scaleAt(float ageScale) {
        float grown = maxScale * ageScale - baseScale;
        return baseScale + grown * grown;
    }

    @Override
    public void tick() {
        float ageScale = this.age / (float) this.lifetime;
        this.setAlpha(ALPHA - ageScale * ALPHA);
        this.quadSize = 2.0F * scaleAt(ageScale);

        if (this.lift > 0 && this.yd < this.lift) this.yd += 0.01D;
        if (this.lift < 0 && this.yd > this.lift) this.yd -= 0.01D;

        this.xd += this.random.nextGaussian() * STRAFE * ageScale;
        this.zd += this.random.nextGaussian() * STRAFE * ageScale;
        this.xd += WIND_X * ageScale;
        this.zd += WIND_Z * ageScale;

        super.tick();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;
        private final float baseScale;
        private final float maxScale;
        private final float lift;

        public Provider(SpriteSet sprites, float baseScale, float maxScale, float lift) {
            this.sprites = sprites;
            this.baseScale = baseScale;
            this.maxScale = maxScale;
            this.lift = lift;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new ChimneyPlumeParticle(level, x, y, z, xSpeed, ySpeed, zSpeed,
                sprites, baseScale, maxScale, lift);
        }
    }
}
