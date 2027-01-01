package org.ffp.hbm1201nuclear.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * The Blue Rinse ground flames. The vanilla soul-flame sprite is already blue; this particle
 * keeps it alive far longer than vanilla (30 seconds instead of ~1) so the ground keeps glowing
 * long after the sphere has faded.
 *
 * <p>Client-only and purely cosmetic: no fire blocks, no damage, no server work. The cloud entity
 * scatters them on the terrain surface inside the growing sphere.</p>
 */
public class SoliniumFlameParticle extends TextureSheetParticle {

    /** 30 seconds; the cloud lives ~7.5 s, so the flames outlast it by ~22 s. */
    private static final int MAX_AGE = 600;

    private final SpriteSet sprites;
    private final float flickerPhase;

    protected SoliniumFlameParticle(ClientLevel level, double x, double y, double z,
                                    SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = MAX_AGE;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.quadSize = 0.45F + this.random.nextFloat() * 0.4F;
        this.flickerPhase = this.random.nextFloat() * Mth.TWO_PI;
        // SpriteSet#get maps age onto the sprite list; lifetime 0 would divide by zero.
        this.setSprite(sprites.get(0, 1));
        // Keep the vanilla blue-white range, with a little cyan variation per particle.
        this.setColor(0.35F + this.random.nextFloat() * 0.2F,
            0.8F + this.random.nextFloat() * 0.15F, 1.0F);
        this.setAlpha(0.0F);
        this.xd = (this.random.nextDouble() - 0.5D) * 0.012D;
        this.yd = 0.004D + this.random.nextDouble() * 0.006D;
        this.zd = (this.random.nextDouble() - 0.5D) * 0.012D;
    }

    @Override
    public void tick() {
        super.tick();
        float alpha = 0.8F;
        if (this.age < 12) {
            alpha *= this.age / 12.0F;
        }
        if (this.age > this.lifetime - 80) {
            alpha *= (this.lifetime - this.age) / 80.0F;
        }
        // Slow flicker: 0.8 .. 1.0, no per-tick random allocation.
        alpha *= 0.9F + 0.1F * Mth.sin(this.age * 0.6F + this.flickerPhase);
        this.setAlpha(Mth.clamp(alpha, 0.0F, 1.0F));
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
            return new SoliniumFlameParticle(level, x, y, z, sprites);
        }
    }
}
