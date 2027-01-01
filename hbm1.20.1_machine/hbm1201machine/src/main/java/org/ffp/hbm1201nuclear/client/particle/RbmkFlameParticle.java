package org.ffp.hbm1201nuclear.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Old {@code ParticleRBMKFlame}: a camera-facing flame billboard that plays the 14-frame
 * {@code rbmk_fire.png} strip, fades in over 20 ticks and out over its last 20 ticks, with a
 * maximum alpha of 0.5. The old renderer used additive blending; this port keeps the textured
 * translucent sheet (the additive variant is a later polish item).
 */
public class RbmkFlameParticle extends TextureSheetParticle {

    private static final int MAX_AGE = 90;
    private static final int FRAMES = 14;

    private final SpriteSet sprites;

    protected RbmkFlameParticle(ClientLevel level, double x, double y, double z,
                                SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = MAX_AGE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.quadSize = (1.0F + this.random.nextFloat()) * 1.5F;
        // SpriteSet#get(age, lifetime) maps age onto the sprite list; the second argument is the
        // denominator of that mapping (0 throws "/ by zero").
        this.setSprite(sprites.get(0, FRAMES - 1));
        this.setAlpha(0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        this.setSprite(this.sprites.get((this.age * 5) % FRAMES, FRAMES - 1));
        float alpha = 0.5F;
        if (this.age < 20) alpha *= this.age / 20.0F;
        if (this.age > this.lifetime - 20) {
            alpha *= (this.lifetime - this.age) / 20.0F;
        }
        this.setAlpha(Math.max(0.0F, alpha));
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
            return new RbmkFlameParticle(level, x, y, z, sprites);
        }
    }
}
