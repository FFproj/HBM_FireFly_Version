package org.ffp.hbm1201machine.common.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * Machine particles.
 *
 * <p>The old smoke stacks used {@code ParticleCoolingTower} ({@code type=tower}) rather than a
 * vanilla smoke particle: one long-lived quad per 2 ticks that grows and fades. Brick and
 * industrial chimneys differ only in the initial scale (0.5 vs 0.75), hence two types sharing the
 * same sprite.
 */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
        DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Hbm1201machine.MODID);

    /** Brick chimney plume (old {@code base=0.5, max=3, lift=10, life=250..300}). */
    public static final RegistryObject<SimpleParticleType> CHIMNEY_PLUME =
        PARTICLES.register("chimney_plume", () -> new SimpleParticleType(true));

    /** Industrial chimney plume (old {@code base=0.75, max=3, lift=10}). */
    public static final RegistryObject<SimpleParticleType> CHIMNEY_PLUME_INDUSTRIAL =
        PARTICLES.register("chimney_plume_industrial", () -> new SimpleParticleType(true));

    /** Large low-count Soyuz exhaust/pad smoke (~1.9 -> 6.4 blocks). */
    public static final RegistryObject<SimpleParticleType> SOYUZ_SMOKE =
        PARTICLES.register("soyuz_smoke", () -> new SimpleParticleType(true));

    /** Enlarged flame spark for the Soyuz engines (1.2-block quad). */
    public static final RegistryObject<SimpleParticleType> SOYUZ_FLAME =
        PARTICLES.register("soyuz_flame", () -> new SimpleParticleType(true));

    /**
     * Arty 16-inch spent casing (old {@code ParticleSpentCasing}): the {@code Straight} casing
     * model with a brass tint, gravity and ground bounces.
     */
    public static final RegistryObject<SimpleParticleType> TURRET_CASING =
        PARTICLES.register("turret_casing", () -> new SimpleParticleType(true));

    /** Jeremy 240mm spent casing: {@code Bottleneck} model, brass tint (old CASINNG240MM). */
    public static final RegistryObject<SimpleParticleType> TURRET_CASING_240 =
        PARTICLES.register("turret_casing_240", () -> new SimpleParticleType(true));

    /**
     * Batched rocket exhaust (old {@code ParticleRocketFlame}): one particle emits ten soft quads,
     * so the launch trail is dense without ten times the particle objects.
     */
    public static final RegistryObject<SimpleParticleType> ROCKET_FLAME =
        PARTICLES.register("rocket_flame", () -> new SimpleParticleType(true));

    /**
     * Missile contrail: same batched ten-quad puff as {@link #ROCKET_FLAME}, but a short
     * 60..80 tick life so the trail follows the missile instead of hanging over the launch site.
     */
    public static final RegistryObject<SimpleParticleType> MISSILE_CONTRAIL =
        PARTICLES.register("missile_contrail", () -> new SimpleParticleType(true));

    /** Custom-missile contrails, one per old {@code FuelType} that had a contrail preset. */
    public static final RegistryObject<SimpleParticleType> MISSILE_CONTRAIL_KEROSENE =
        PARTICLES.register("missile_contrail_kerosene", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> MISSILE_CONTRAIL_SOLID =
        PARTICLES.register("missile_contrail_solid", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> MISSILE_CONTRAIL_HYDROGEN =
        PARTICLES.register("missile_contrail_hydrogen", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> MISSILE_CONTRAIL_BALEFIRE =
        PARTICLES.register("missile_contrail_balefire", () -> new SimpleParticleType(true));

    /** Old {@code ParticleRBMKFlame}: the burning wreck's 14-frame flame billboard. */
    public static final RegistryObject<SimpleParticleType> RBMK_FLAME =
        PARTICLES.register("rbmk_flame", () -> new SimpleParticleType(true));

    /**
     * Old {@code ParticleRadiationFog} ({@code type=radFog}): a 7.5-block haze built from 25
     * scattered quads, tinted {@code (0.85, 0.9, 0.5)} and peaking at alpha 0.125. Sent by the
     * chunk radiation fog pass for chunks above 100 RAD/s.
     */
    public static final RegistryObject<SimpleParticleType> RADIATION_FOG =
        PARTICLES.register("rad_fog", () -> new SimpleParticleType(true));

    /**
     * Old {@code schrabfog} ({@code EntityAuraFX} tinted cyan): the small aura around
     * schrabidium-family storage blocks and the high-dose player sparkles.
     */
    public static final RegistryObject<SimpleParticleType> SCHRAB_FOG =
        PARTICLES.register("schrab_fog", () -> new SimpleParticleType(true));

    /**
     * The Blue Rinse ground flames: long-lived blue soul-flame billboards scattered on the
     * terrain by {@code SoliniumCloudEntity}. Client-only, no blocks and no damage.
     */
    public static final RegistryObject<SimpleParticleType> SOLINIUM_FLAME =
        PARTICLES.register("solinium_flame", () -> new SimpleParticleType(true));

    private ModParticles() {}

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
