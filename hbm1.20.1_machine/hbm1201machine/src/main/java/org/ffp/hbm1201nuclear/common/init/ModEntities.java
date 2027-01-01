package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;
import org.ffp.hbm1201nuclear.common.entity.FalloutDryingEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutRainEntity;
import org.ffp.hbm1201nuclear.common.entity.FalloutUnderGroundEntity;
import org.ffp.hbm1201nuclear.common.entity.FallingNukeEntity;
import org.ffp.hbm1201nuclear.common.entity.FireworksRocketEntity;
import org.ffp.hbm1201nuclear.common.entity.FleijaCloudEntity;
import org.ffp.hbm1201nuclear.common.entity.GlowingOneEntity;
import org.ffp.hbm1201nuclear.common.entity.NuclearCreeper;
import org.ffp.hbm1201nuclear.common.entity.NukeCloudMk4Entity;
import org.ffp.hbm1201nuclear.common.entity.NukeMukeEntity;
import org.ffp.hbm1201nuclear.common.entity.NukeTorexEntity;
import org.ffp.hbm1201nuclear.common.entity.Sa328Chicken;
import org.ffp.hbm1201nuclear.common.entity.Sa328Phantom;
import org.ffp.hbm1201nuclear.common.entity.ShrapnelEntity;
import org.ffp.hbm1201nuclear.common.entity.SoliniumCloudEntity;
import org.ffp.hbm1201nuclear.common.entity.WildfireChicken;
import org.ffp.hbm1201nuclear.common.entity.WildfirePhantom;

/** Entity registry for the nuclear module. */
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Hbm1201nuclear.MODID);

    /** Old {@code EntityCreeperNuclear}: radiation aura + nuclear detonation. */
    public static final RegistryObject<EntityType<NuclearCreeper>> NUCLEAR_CREEPER =
        ENTITIES.register("nuclear_creeper", () -> EntityType.Builder
            .<NuclearCreeper>of(NuclearCreeper::new, MobCategory.MONSTER)
            .sized(0.6F, 1.7F)
            .clientTrackingRange(8)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "nuclear_creeper").toString()));

    /** Community edition {@code EntityDrying}: the water evaporate/fill pass around a nuke. */
    public static final RegistryObject<EntityType<FalloutDryingEntity>> FALLOUT_DRYING =
        ENTITIES.register("fallout_drying", () -> EntityType.Builder
            .<FalloutDryingEntity>of(FalloutDryingEntity::new, MobCategory.MISC)
            .sized(4.0F, 20.0F)
            .clientTrackingRange(8)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "fallout_drying").toString()));

    /** Old {@code EntityGlowingOne}: the irradiated zombie left by a nuke. */
    public static final RegistryObject<EntityType<GlowingOneEntity>> GLOWING_ONE =
        ENTITIES.register("glowing_one", () -> EntityType.Builder
            .<GlowingOneEntity>of(GlowingOneEntity::new, MobCategory.MONSTER)
            .sized(0.6F, 1.95F)
            .clientTrackingRange(8)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "glowing_one").toString()));

    /** Old {@code EntityNukeTorex}: mushroom cloud, simulated client-side, never saved. */
    public static final RegistryObject<EntityType<NukeTorexEntity>> NUKE_TOREX =
        ENTITIES.register("nuke_torex", () -> EntityType.Builder
            .<NukeTorexEntity>of(NukeTorexEntity::new, MobCategory.MISC)
            .sized(1.0F, 50.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "nuke_torex").toString()));

    /**
     * Community edition {@code EntityNukeCloudSmall}: model mushroom + billboard cloudlet ring
     * (see {@code NukeCloudMk4Entity}). Client-simulated, only age/scale/type are synced.
     */
    public static final RegistryObject<EntityType<NukeCloudMk4Entity>> NUKE_CLOUD_MK4 =
        ENTITIES.register("nuke_cloud_mk4", () -> EntityType.Builder
            .<NukeCloudMk4Entity>of(NukeCloudMk4Entity::new, MobCategory.MISC)
            .sized(20.0F, 40.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "nuke_cloud_mk4").toString()));

    /** Old {@code ParticleMukeFlash/Wave/Cloud}: cheap particle cloud, client-simulated. */
    public static final RegistryObject<EntityType<NukeMukeEntity>> NUKE_MUKE =
        ENTITIES.register("nuke_muke", () -> EntityType.Builder
            .<NukeMukeEntity>of(NukeMukeEntity::new, MobCategory.MISC)
            .sized(1.0F, 50.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "nuke_muke").toString()));

    /**
     * Community edition {@code EntityFalloutUnderGround}: the invisible sphere pass that paints
     * the crater shell with sellafite before the fallout rain starts.
     */
    public static final RegistryObject<EntityType<FalloutUnderGroundEntity>> FALLOUT_UNDERGROUND =
        ENTITIES.register("fallout_underground", () -> EntityType.Builder
            .<FalloutUnderGroundEntity>of(FalloutUnderGroundEntity::new, MobCategory.MISC)
            .sized(4.0F, 20.0F)
            .clientTrackingRange(8)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "fallout_underground").toString()));

    /** Old {@code EntityFalloutRain}: ash layer + fire pass over the fallout radius. */
    public static final RegistryObject<EntityType<FalloutRainEntity>> FALLOUT_RAIN =
        ENTITIES.register("fallout_rain", () -> EntityType.Builder
            .<FalloutRainEntity>of(FalloutRainEntity::new, MobCategory.MISC)
            .sized(4.0F, 20.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "fallout_rain").toString()));

    /**
     * Old {@code EntityCloudSolinium}: the expanding cyan sphere of The Blue Rinse. Client-side
     * visual only; the server spawns it for {@code maxAge} ticks and never saves it.
     */
    public static final RegistryObject<EntityType<SoliniumCloudEntity>> SOLINIUM_CLOUD =
        ENTITIES.register("solinium_cloud", () -> EntityType.Builder
            .<SoliniumCloudEntity>of(SoliniumCloudEntity::new, MobCategory.MISC)
            .sized(1.0F, 1.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "solinium_cloud").toString()));

    /**
     * Old {@code EntityCloudFleija}: the cyan ball and shockwave of F.L.E.I.J.A. Client-side
     * visual only; the server spawns it for {@code maxAge} ticks and never saves it.
     */
    public static final RegistryObject<EntityType<FleijaCloudEntity>> FLEIJA_CLOUD =
        ENTITIES.register("fleija_cloud", () -> EntityType.Builder
            .<FleijaCloudEntity>of(FleijaCloudEntity::new, MobCategory.MISC)
            .sized(1.0F, 1.0F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "fleija_cloud").toString()));

    /** Old {@code EntityFireworks}: one rising letter of the fireworks display. */
    public static final RegistryObject<EntityType<FireworksRocketEntity>> FIREWORK_ROCKET =
        ENTITIES.register("firework_rocket", () -> EntityType.Builder
            .<FireworksRocketEntity>of(FireworksRocketEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "firework_rocket").toString()));

    /** Old {@code EntityShrapnel}: the anti-personnel mine's fragments. */
    public static final RegistryObject<EntityType<ShrapnelEntity>> SHRAPNEL =
        ENTITIES.register("shrapnel", () -> EntityType.Builder
            .<ShrapnelEntity>of(ShrapnelEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "shrapnel").toString()));

    /** Old {@code EntityFallingNuke}: the custom nuke with the falling upgrade. */
    public static final RegistryObject<EntityType<FallingNukeEntity>> FALLING_NUKE =
        ENTITIES.register("falling_nuke", () -> EntityType.Builder
            .<FallingNukeEntity>of(FallingNukeEntity::new, MobCategory.MISC)
            .sized(1.0F, 1.0F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .fireImmune()
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "falling_nuke").toString()));

    /** Green wildfire chicken; vanilla chicken AI/attributes. */
    public static final RegistryObject<EntityType<WildfireChicken>> WILDFIRE_CHICKEN =
        ENTITIES.register("wildfire_chicken", () -> EntityType.Builder
            .<WildfireChicken>of(WildfireChicken::new, MobCategory.CREATURE)
            .sized(0.4F, 0.7F)
            .clientTrackingRange(10)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "wildfire_chicken").toString()));

    /** Blue SA328 chicken; vanilla chicken AI/attributes. */
    public static final RegistryObject<EntityType<Sa328Chicken>> SA328_CHICKEN =
        ENTITIES.register("sa328_chicken", () -> EntityType.Builder
            .<Sa328Chicken>of(Sa328Chicken::new, MobCategory.CREATURE)
            .sized(0.4F, 0.7F)
            .clientTrackingRange(10)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "sa328_chicken").toString()));

    /** Green wildfire phantom; vanilla phantom AI/attributes. */
    public static final RegistryObject<EntityType<WildfirePhantom>> WILDFIRE_PHANTOM =
        ENTITIES.register("wildfire_phantom", () -> EntityType.Builder
            .<WildfirePhantom>of(WildfirePhantom::new, MobCategory.MONSTER)
            .sized(0.9F, 0.5F)
            .clientTrackingRange(10)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "wildfire_phantom").toString()));

    /** Blue SA328 phantom; vanilla phantom AI/attributes. */
    public static final RegistryObject<EntityType<Sa328Phantom>> SA328_PHANTOM =
        ENTITIES.register("sa328_phantom", () -> EntityType.Builder
            .<Sa328Phantom>of(Sa328Phantom::new, MobCategory.MONSTER)
            .sized(0.9F, 0.5F)
            .clientTrackingRange(10)
            .build(new ResourceLocation(Hbm1201nuclear.MODID, "sa328_phantom").toString()));

    private ModEntities() {}

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
