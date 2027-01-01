package org.ffp.hbm1201nuclear.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Port of the old {@code schrabfog} effect: vanilla {@code EntityAuraFX} tinted cyan
 * {@code (0, 1, 1)}. Spawned on the open faces of schrabidium-family storage blocks and, for
 * players above 600 rads, as the "radiation sparkle" around the body.
 *
 * <p>Old {@code EntityAuraFX}: small quad, random life of {@code 8 / (rand * 0.8 + 0.2)} ticks
 * (8..40), no clipping, damped motion.</p>
 */
public class SchrabAuraParticle extends TextureSheetParticle {

    protected SchrabAuraParticle(ClientLevel level, double x, double y, double z,
                                 double xSpeed, double ySpeed, double zSpeed,
                                 SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.lifetime = (int) (8.0D / (this.random.nextDouble() * 0.8D + 0.2D));
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.98F;
        this.quadSize = 0.75F;
        this.setColor(0.0F, 1.0F, 1.0F);
        this.setAlpha(1.0F);
        this.pickSprite(sprites);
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
            return new SchrabAuraParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
