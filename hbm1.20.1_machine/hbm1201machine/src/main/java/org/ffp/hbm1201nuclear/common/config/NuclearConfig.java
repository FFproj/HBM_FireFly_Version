package org.ffp.hbm1201nuclear.common.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * Nuclear/radiation configuration, the 1.20.1 counterpart of the old {@code RadiationConfig}.
 *
 * <p>Only the keys that the old code actually <em>reads</em> are exposed. The old file also had
 * {@code worldRad} and {@code worldRadThreshold}, but {@code ChunkRadiationHandlerSimple
 * .handleWorldDestruction} hard-codes 10 operations / 10 RADs / 5 chunks and never reads them —
 * they are intentionally not ported. PRISM, fibrosis (digamma) and the pollution block are not
 * ported yet, so their keys are absent instead of silently inert.</p>
 *
 * <p>Server-authoritative: registered as a {@code SERVER} config, values are cached on load and
 * read from the static fields in hot paths.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NuclearConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    // --- chunk radiation visuals (field/dose switches live in core Config) ------
    public static final ForgeConfigSpec.IntValue FOG_THRESHOLD = BUILDER
        .comment("Radiation in RAD/s required for the chunk fog to spawn (old fogRad).")
        .defineInRange("radiation.fogThreshold", 100, 0, 100_000);

    public static final ForgeConfigSpec.IntValue FOG_CHANCE = BUILDER
        .comment("1:n chance per second for a hot chunk to spawn fog (old fogCh).")
        .defineInRange("radiation.fogChance", 20, 1, 10_000);

    public static final ForgeConfigSpec.BooleanValue WORLD_DESTRUCTION = BUILDER
        .comment("Whether high radiation levels convert the surface to waste (old worldRadEffects).")
        .define("radiation.worldDestruction", true);

    public static final ForgeConfigSpec.BooleanValue CLEANUP_DEAD_DIRT = BUILDER
        .comment("Whether waste earth/leaves always decay back to dirt, not only in darkness.")
        .define("radiation.cleanupDeadDirt", false);

    // --- nuke pacing -----------------------------------------------------------
    /** Which mushroom-cloud effect a blast spawns. */
    public enum CloudStyle {
        /** Old small-nuke particles: 194 explosion sprites + shockwave + flare (cheap). */
        MUKE,
        /** Old {@code EntityNukeTorex}: tens of thousands of billboards (expensive). */
        TOREX,
        /** Community edition: mush.obj + 11-stage textures + billboard ring + cone flash. */
        MK4
    }

    public static final ForgeConfigSpec.EnumValue<CloudStyle> CLOUD_STYLE = BUILDER
        .comment("Mushroom cloud effect: MUKE = the new particle cloud (a few hundred sprites,",
            "cheap), TOREX = the full billboard cloud (old look, very expensive),",
            "MK4 = the community edition's model mushroom (medium cost).")
        .defineEnum("nuke.cloudStyle", CloudStyle.MUKE);

    public static final ForgeConfigSpec.IntValue TSAR_MAN_RADIUS = BUILDER
        .comment("Old BombConfig.manRadius: yield of a Tsar Bomba loaded with four lens arrays",
            "and a plutonium core but WITHOUT the tsar core (175 in 1.7.10).")
        .defineInRange("nuke.tsarManRadius", 175, 50, 500);

    public static final ForgeConfigSpec.IntValue TSAR_RADIUS = BUILDER
        .comment("Old BombConfig.tsarRadius: yield of a fully loaded Tsar Bomba. The old default",
            "is 500: the crater streams from the first tick, but the full ray spiral still takes",
            "roughly 6.5 minutes at 20 TPS (collection scales with radius cubed).")
        .defineInRange("nuke.tsarRadius", 500, 50, 500);

    public static final ForgeConfigSpec.IntValue N2_RADIUS = BUILDER
        .comment("Old BombConfig.n2Radius: yield of the fully charged N² Mine. The old blast",
            "uses statFacNoRad, so this radius carves a crater without airburst radiation or",
            "fallout rain; lower it to benchmark the crater.")
        .defineInRange("nuke.n2Radius", 200, 50, 500);

    public static final ForgeConfigSpec.IntValue PROTOTYPE_RADIUS = BUILDER
        .comment("Old BombConfig.prototypeRadius: yield of the Prototype warhead (150 in",
            "1.7.10). The blast is the F.L.E.I.J.A. perfect sphere.")
        .defineInRange("nuke.prototypeRadius", 150, 50, 500);

    public static final ForgeConfigSpec.IntValue MISSILE_RADIUS = BUILDER
        .comment("Old BombConfig.missileRadius: yield of the det_nuke missile warhead charge",
            "(100 in 1.7.10).")
        .defineInRange("nuke.missileRadius", 100, 20, 500);

    public static final ForgeConfigSpec.IntValue BOY_RADIUS = BUILDER
        .comment("Old BombConfig.boyRadius: yield of Little Boy (120 in 1.7.10).")
        .defineInRange("nuke.boyRadius", 120, 50, 500);

    public static final ForgeConfigSpec.IntValue GADGET_RADIUS = BUILDER
        .comment("Old BombConfig.gadgetRadius: yield of The Gadget (150 in 1.7.10).")
        .defineInRange("nuke.gadgetRadius", 150, 50, 500);

    public static final ForgeConfigSpec.IntValue MAN_RADIUS = BUILDER
        .comment("Old BombConfig.manRadius: yield of Fat Man, and of Ivy Mike's mandatory load (175).")
        .defineInRange("nuke.manRadius", 175, 50, 500);

    public static final ForgeConfigSpec.IntValue MIKE_RADIUS = BUILDER
        .comment("Old BombConfig.mikeRadius: yield of a fully loaded Ivy Mike, with the optional",
            "deuterium stage (250 in 1.7.10).")
        .defineInRange("nuke.mikeRadius", 250, 50, 500);

    public static final ForgeConfigSpec.IntValue FLEIJA_RADIUS = BUILDER
        .comment("Old BombConfig.fleijaRadius: yield of F.L.E.I.J.A. (50 in 1.7.10). The old",
            "bomb used the MK3 fleija crater; this port routes every nuclear blast through the",
            "shared Balefire column engine.")
        .defineInRange("nuke.fleijaRadius", 50, 10, 500);

    public static final ForgeConfigSpec.IntValue SOLINIUM_RADIUS = BUILDER
        .comment("Old BombConfig.soliniumRadius: yield of The Blue Rinse (150 in 1.7.10).")
        .defineInRange("nuke.soliniumRadius", 150, 50, 500);

    // --- custom nuke caps (old BombConfig.maxCustom*Radius) --------------------
    public static final ForgeConfigSpec.IntValue CUSTOM_TNT_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomTNTRadius: conventional-stage cap of the custom nuke.")
        .defineInRange("nuke.customTntRadius", 150, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_NUKE_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomNukeRadius: fission-stage cap of the custom nuke.")
        .defineInRange("nuke.customNukeRadius", 200, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_HYDRO_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomHydroRadius: thermonuclear-stage cap.")
        .defineInRange("nuke.customHydroRadius", 350, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_BALE_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomBaleRadius: balefire/antimatter-stage cap.")
        .defineInRange("nuke.customBaleRadius", 350, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_SCHRAB_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomSchrabRadius: schrabidium-stage cap.")
        .defineInRange("nuke.customSchrabRadius", 250, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_SOL_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomSolRadius: solinium-stage cap.")
        .defineInRange("nuke.customSolRadius", 250, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_DIRTY_RADIUS = BUILDER
        .comment("Old BombConfig.maxCustomDirtyRadius: salted-stage cap (fallout multiplier).")
        .defineInRange("nuke.customDirtyRadius", 100, 0, 500);

    public static final ForgeConfigSpec.IntValue CUSTOM_EUPH_LEVEL = BUILDER
        .comment("Old BombConfig.maxCustomEuphLvl: anti-mass-stage cap (the chaos blast radius).")
        .defineInRange("nuke.customEuphLevel", 150, 0, 500);

    public static final ForgeConfigSpec.IntValue BALEFIRE_RADIUS = BUILDER
        .comment("Old BombConfig.fstbmbRadius? The Balefire bomb's destructionRange is 250 in",
            "1.7.10 (hard-coded in TileEntityNukeBalefire). The balefire crater is built from",
            "surface shafts, so its depth is 10 + radius * 0.25 blocks.")
        .defineInRange("nuke.balefireRadius", 250, 50, 500);

    public static final ForgeConfigSpec.EnumValue<CloudStyle> BALEFIRE_CLOUD_STYLE = BUILDER
        .comment("Cloud for the Balefire bomb. MK4 (default) is the community edition's",
            "statFacBale equivalent: the model mushroom with the balefire texture set, spawned",
            "5 blocks higher. MUKE is the cheapest, TOREX the old 1.7.10 green billboard cloud.",
            "The generic nuke.cloudStyle does not affect the Balefire bomb.")
        .defineEnum("nuke.balefireCloudStyle", CloudStyle.MK4);

    public static final ForgeConfigSpec.IntValue CLOUD_LIFETIME = BUILDER
        .comment("Maximum lifetime in ticks of the MK4 (community edition) mushroom cloud.",
            "The old EntityNukeCloudSmall formula 0.25*(R+16)^2 is 14.7 minutes at R=250 and",
            "55 minutes at R=500, which reads as a cloud that never disappears. The cloud",
            "fades out over its last 100 ticks and is removed at this lifetime.")
        .defineInRange("nuke.cloudLifetime", 1200, 120, 36000);

    public static final ForgeConfigSpec.BooleanValue BALEFIRE_SPREADS = BUILDER
        .comment("Old Balefire extends BlockFire and spreads through flammable blocks. That is",
            "faithful but a balefire crater places thousands of flames, and in a forest they",
            "will burn the whole area (and cost TPS). Set false to keep the flames static.")
        .define("nuke.balefireSpreads", true);

    public static final ForgeConfigSpec.IntValue BALEFIRE_COUNTDOWN = BUILDER
        .comment("Ticks between the Balefire bomb's GUI start button and the detonation",
            "(old default 18000 = 15 minutes). Redstone/detonator still trigger it instantly.")
        .defineInRange("nuke.balefireCountdown", 18000, 20, 72000);

    public static final ForgeConfigSpec.BooleanValue HUD_FLASH = BUILDER
        .comment("Old RenderTorex white screen flash (5 s additive overlay, old NUKE_HUD_FLASH).")
        .define("nuke.hudFlash", true);

    public static final ForgeConfigSpec.BooleanValue FALLOUT_RAIN = BUILDER
        .comment("Spawn the old EntityFalloutRain pass after a blast (ash layers, surface fires).")
        .define("nuke.falloutRain", true);

    public static final ForgeConfigSpec.BooleanValue FALLOUT_UNDERGROUND = BUILDER
        .comment("Run the community edition underground fallout sphere before the rain: 1024",
            "Fibonacci-sphere rays per tick paint the crater shell with sellafite and radiate",
            "the area.")
        .define("nuke.falloutUnderground", true);

    public static final ForgeConfigSpec.IntValue FALLOUT_WATER_LEVEL = BUILDER
        .comment("Water level used when filling a crater: 0 = dimension sea level, positive =",
            "absolute Y, negative = that many blocks below sea level.")
        .defineInRange("nuke.falloutWaterLevel", 0, -256, 320);

    public static final ForgeConfigSpec.BooleanValue CRATER_BIOMES = BUILDER
        .comment("Rewrite the surface biome during the fallout pass (inner crater <15%, crater",
            "<55%, outer crater for the rest; old WorldConfig.enableCraterBiomes). The crater",
            "biomes give the old grey-green sky, fog and grass colours.")
        .define("nuke.craterBiomes", true);

    public static final ForgeConfigSpec.BooleanValue FALLOUT_WEATHER = BUILDER
        .comment("Community edition EntityFalloutRain: when a fallout pass finishes, a large",
            "area turns the sky overcast. scale > 160 starts a thunderstorm, scale > 80 rain",
            "only (scale is 2.5x the blast radius by default). The old 1.7.10 fallout rain did",
            "not change the weather; this is the community edition's aftermath.")
        .define("nuke.falloutWeather", true);

    public static final ForgeConfigSpec.IntValue FALLOUT_WEATHER_TICKS = BUILDER
        .comment("How long the fallout rain/thunder lasts, in ticks (old RadiationConfig.rain;",
            "the old default 0 disabled the weather entirely). 12000 = 10 minutes.")
        .defineInRange("nuke.falloutWeatherTicks", 12000, 0, 72000);

    public static final ForgeConfigSpec.BooleanValue PARTICLE_QUALITY = BUILDER
        .comment("Scale the Torex cloud density with the vanilla particle setting. The old cloud",
            "ignored that setting, so this is off by default.")
        .define("nuke.particleQuality", false);

    public static final ForgeConfigSpec.IntValue FALLOUT_DELAY = BUILDER
        .comment("Ticks between fallout chunk batches (old BombConfig.fDelay).")
        .defineInRange("nuke.falloutDelay", 4, 1, 100);

    public static final ForgeConfigSpec.BooleanValue FALLOUT_CONVERT = BUILDER
        .comment("Community edition stomp block transformations: sellafite rings by distance and",
            "stone depth, waste dirt/earth/leaves/logs/planks and scorched ores. Disable to keep",
            "only the old ash layer and surface fires.")
        .define("nuke.falloutConvert", true);

    public static final ForgeConfigSpec.IntValue FALLOUT_COLLAPSE = BUILDER
        .comment("Chance (percent) that unsupported blocks above a shallow gap collapse during",
            "the fallout pass (old RadiationConfig 6.13_blocksFallingChance). -1 disables.")
        .defineInRange("nuke.falloutCollapse", 100, -1, 100);

    public static final ForgeConfigSpec.BooleanValue SELLAFIELD_COOLING = BUILDER
        .comment("Old BlockSellafield cooling: sellafield_core -> _4 -> _3 -> _2 -> _1 -> _0",
            "-> slaked on scheduled ticks. Disable to keep permanent sellafite deposits.")
        .define("nuke.sellafieldCooling", true);

    public static final ForgeConfigSpec.IntValue TOREX_CLOUDLET_BUDGET = BUILDER
        .comment("Hard cap on simultaneous mushroom-cloud billboards; 0 = unlimited (old Torex).",
            "The old cloud reaches ~32k live at radius 120; set a cap on weak clients.")
        .defineInRange("nuke.cloudletBudget", 0, 0, 500_000);

    public static final ForgeConfigSpec.IntValue TOREX_SHOCK_PUFFS = BUILDER
        .comment("Per-tick cap for the ground shock ring (old EntityNukeTorex spawned tick*5,",
            "up to 745 per tick at tick 149).")
        .defineInRange("nuke.shockPuffs", 745, 1, 1024);

    // --- hazards (old RadiationConfig HAZ_* toggles) ---------------------------
    public static final ForgeConfigSpec.BooleanValue DISABLE_ASBESTOS = BUILDER
        .comment("Disables asbestos hazards (inert until the lung system is ported).")
        .define("hazard.disableAsbestos", false);

    public static final ForgeConfigSpec.BooleanValue DISABLE_COAL = BUILDER
        .comment("Disables coal-dust hazards (inert until the lung system is ported).")
        .define("hazard.disableCoal", false);

    public static final ForgeConfigSpec.BooleanValue DISABLE_HOT = BUILDER
        .comment("Disables hot (ignition) hazards.")
        .define("hazard.disableHot", false);

    public static final ForgeConfigSpec.BooleanValue DISABLE_EXPLOSIVE = BUILDER
        .comment("Disables explosive hazards (burning stacks detonating).")
        .define("hazard.disableExplosive", false);

    public static final ForgeConfigSpec.BooleanValue DISABLE_HYDROACTIVE = BUILDER
        .comment("Disables hydroactive hazards (items detonating in water).")
        .define("hazard.disableHydroactive", false);

    public static final ForgeConfigSpec.BooleanValue DISABLE_BLINDING = BUILDER
        .comment("Disables blinding hazards.")
        .define("hazard.disableBlinding", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    // Cached values (old defaults); refreshed on every (re)load.
    public static int fogThreshold = 100;
    public static int fogChance = 20;
    public static boolean worldDestruction = true;
    public static boolean cleanupDeadDirt = false;
    public static CloudStyle cloudStyle = CloudStyle.MUKE;
    public static int tsarManRadius = 175;
    public static int tsarRadius = 500;
    public static int n2Radius = 200;
    public static int missileRadius = 100;
    public static int prototypeRadius = 150;
    public static int boyRadius = 120;
    public static int gadgetRadius = 150;
    public static int manRadius = 175;
    public static int mikeRadius = 250;
    public static int fleijaRadius = 50;
    public static int soliniumRadius = 150;
    public static int customTntRadius = 150;
    public static int customNukeRadius = 200;
    public static int customHydroRadius = 350;
    public static int customBaleRadius = 350;
    public static int customSchrabRadius = 250;
    public static int customSolRadius = 250;
    public static int customDirtyRadius = 100;
    public static int customEuphLevel = 150;
    public static int balefireRadius = 250;
    public static int balefireCountdown = 18000;
    public static int cloudLifetime = 1200;
    public static boolean balefireSpreads = true;
    public static CloudStyle balefireCloudStyle = CloudStyle.MK4;
    public static boolean hudFlash = true;
    public static boolean falloutRain = true;
    public static boolean falloutUnderground = true;
    public static int falloutWaterLevel = 0;
    public static boolean craterBiomes = true;
    public static int falloutDelay = 4;
    public static boolean falloutConvert = true;
    public static int falloutCollapse = 100;
    public static boolean sellafieldCooling = true;
    public static int torexCloudletBudget = 0;
    public static int torexShockPuffs = 745;
    public static boolean falloutWeather = true;
    public static int falloutWeatherTicks = 12000;
    public static boolean particleQuality = false;
    public static boolean disableAsbestos = false;
    public static boolean disableCoal = false;
    public static boolean disableHot = false;
    public static boolean disableExplosive = false;
    public static boolean disableHydroactive = false;
    public static boolean disableBlinding = false;

    private NuclearConfig() {}

    @SubscribeEvent
    public static void onLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        fogThreshold = FOG_THRESHOLD.get();
        fogChance = FOG_CHANCE.get();
        worldDestruction = WORLD_DESTRUCTION.get();
        cleanupDeadDirt = CLEANUP_DEAD_DIRT.get();
        cloudStyle = CLOUD_STYLE.get();
        tsarManRadius = TSAR_MAN_RADIUS.get();
        tsarRadius = TSAR_RADIUS.get();
        n2Radius = N2_RADIUS.get();
        missileRadius = MISSILE_RADIUS.get();
        prototypeRadius = PROTOTYPE_RADIUS.get();
        boyRadius = BOY_RADIUS.get();
        gadgetRadius = GADGET_RADIUS.get();
        manRadius = MAN_RADIUS.get();
        mikeRadius = MIKE_RADIUS.get();
        fleijaRadius = FLEIJA_RADIUS.get();
        soliniumRadius = SOLINIUM_RADIUS.get();
        customTntRadius = CUSTOM_TNT_RADIUS.get();
        customNukeRadius = CUSTOM_NUKE_RADIUS.get();
        customHydroRadius = CUSTOM_HYDRO_RADIUS.get();
        customBaleRadius = CUSTOM_BALE_RADIUS.get();
        customSchrabRadius = CUSTOM_SCHRAB_RADIUS.get();
        customSolRadius = CUSTOM_SOL_RADIUS.get();
        customDirtyRadius = CUSTOM_DIRTY_RADIUS.get();
        customEuphLevel = CUSTOM_EUPH_LEVEL.get();
        balefireRadius = BALEFIRE_RADIUS.get();
        balefireCountdown = BALEFIRE_COUNTDOWN.get();
        cloudLifetime = CLOUD_LIFETIME.get();
        balefireSpreads = BALEFIRE_SPREADS.get();
        balefireCloudStyle = BALEFIRE_CLOUD_STYLE.get();
        hudFlash = HUD_FLASH.get();
        falloutRain = FALLOUT_RAIN.get();
        falloutUnderground = FALLOUT_UNDERGROUND.get();
        falloutWaterLevel = FALLOUT_WATER_LEVEL.get();
        craterBiomes = CRATER_BIOMES.get();
        falloutDelay = FALLOUT_DELAY.get();
        falloutConvert = FALLOUT_CONVERT.get();
        falloutCollapse = FALLOUT_COLLAPSE.get();
        sellafieldCooling = SELLAFIELD_COOLING.get();
        falloutWeather = FALLOUT_WEATHER.get();
        falloutWeatherTicks = FALLOUT_WEATHER_TICKS.get();
        particleQuality = PARTICLE_QUALITY.get();
        torexCloudletBudget = TOREX_CLOUDLET_BUDGET.get();
        torexShockPuffs = TOREX_SHOCK_PUFFS.get();
        disableAsbestos = DISABLE_ASBESTOS.get();
        disableCoal = DISABLE_COAL.get();
        disableHot = DISABLE_HOT.get();
        disableExplosive = DISABLE_EXPLOSIVE.get();
        disableHydroactive = DISABLE_HYDROACTIVE.get();
        disableBlinding = DISABLE_BLINDING.get();
    }
}
