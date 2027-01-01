package org.ffp.hbm1201machine.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Larger replacement for vanilla {@code FLAME} sparks: a short-lived 1.2-block flame that shrinks
 * and fades. The vanilla flame particle is too small next to the 5x50 rocket.
 */
public class SoyuzFlameParticle extends TextureSheetParticle {

    private static final float BASE_SCALE = 1.2F;
    private static final float ALPHA = 0.95F;

    protected SoyuzFlameParticle(ClientLevel level, double x, double y, double z,
                                 double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        this.lifetime = 10 + this.random.nextInt(8);
        this.hasPhysics = false;
        this.friction = 0.9F;
        this.quadSize = BASE_SCALE;
        this.setColor(1.0F, 0.72F, 0.3F);
        this.setAlpha(ALPHA);
        this.xd = xSpeed;
        this.yd = ySpeed + 0.03D;
        this.zd = zSpeed;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        float ageScale = this.age / (float) this.lifetime;
        this.setAlpha(ALPHA * (1.0F - ageScale));
        this.quadSize = BASE_SCALE * (1.0F - 0.55F * ageScale);
        this.xd += this.random.nextGaussian() * 0.01D;
        this.yd += 0.02D;
        super.tick();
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
            return new SoyuzFlameParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
