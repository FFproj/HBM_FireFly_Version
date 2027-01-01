package com.fireflytech.core.common.config;

import org.jetbrains.annotations.ApiStatus;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import com.fireflytech.core.FireFlyTechCore;

/**
 * Core configuration. Content modules declare their own config, but cross-cutting
 * engine defaults (energy rates, master switches) live here.
 */
@Mod.EventBusSubscriber(modid = FireFlyTechCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
@ApiStatus.Internal
public final class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    // --- energy (native FE) ---
    public static final ForgeConfigSpec.IntValue DEFAULT_ENERGY_CAPACITY = BUILDER
        .comment("Default energy buffer capacity (FE) for machines that do not specify their own.")
        .defineInRange("energy.defaultCapacity", 100_000, 1, Integer.MAX_VALUE);

    public static final ForgeConfigSpec.IntValue DEFAULT_ENERGY_RATE = BUILDER
        .comment("Default energy transfer rate (FE/t) for machines/cables that do not specify their own.")
        .defineInRange("energy.defaultRate", 1_000, 1, Integer.MAX_VALUE);

    // --- engine master switches ---
    public static final ForgeConfigSpec.BooleanValue RADIATION_ENABLED = BUILDER
        .comment("Master switch for the radiation engine.")
        .define("radiation.enabled", true);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_ENABLED = BUILDER
        .comment("Master switch for the explosion engine.")
        .define("explosion.enabled", true);

    // --- radiation field / dose ---
    public static final ForgeConfigSpec.BooleanValue RADIATION_CHUNK_FIELD = BUILDER
        .comment("Chunk radiation field: spread, decay, world destruction and fog. Entity dose",
            "and item hazards keep running when this is off.")
        .define("radiation.chunkField", true);

    public static final ForgeConfigSpec.DoubleValue RADIATION_NETHER_AMBIENT = BUILDER
        .comment("Ambient radiation in the nether, in RAD/s (old hellRad).")
        .defineInRange("radiation.netherAmbient", 0.1D, 0.0D, 100.0D);

    public static final ForgeConfigSpec.BooleanValue CONTAMINATION_ENABLED = BUILDER
        .comment("Master switch for entity radiation dose and radiation sickness.")
        .define("contamination.enabled", true);

    // --- pollution (soot / poison / heavy metal / fallout) ---
    public static final ForgeConfigSpec.BooleanValue POLLUTION_ENABLED = BUILDER
        .comment("Master switch for the chunk pollution system.")
        .define("pollution.enabled", true);

    public static final ForgeConfigSpec.DoubleValue POLLUTION_MULTIPLIER = BUILDER
        .comment("Multiplier applied to every pollution increment (old MobConfig.pollutionMult).")
        .defineInRange("pollution.multiplier", 3.0D, 0.0D, 100.0D);

    public static final ForgeConfigSpec.DoubleValue POLLUTION_MOB_THRESHOLD = BUILDER
        .comment("Soot level required to buff newly spawned hostile mobs (old buffMobThreshold).")
        .defineInRange("pollution.mobThreshold", 15.0D, 0.0D, 10_000.0D);

    public static final ForgeConfigSpec.BooleanValue POLLUTION_POISON = BUILDER
        .comment("Poison pollution applies poison/wither (old enablePoison).")
        .define("pollution.poison", true);

    public static final ForgeConfigSpec.BooleanValue POLLUTION_LEAD = BUILDER
        .comment("Heavy-metal pollution applies lead poisoning (old enableLeadPoisoning).")
        .define("pollution.lead", true);

    public static final ForgeConfigSpec.BooleanValue POLLUTION_SOOT = BUILDER
        .comment("Soot pollution makes players cough and, at high levels, weakens them.")
        .define("pollution.soot", true);

    public static final ForgeConfigSpec.BooleanValue POLLUTION_LEAD_FROM_BLOCKS = BUILDER
        .comment("Breaking blocks in heavy-metal pollution applies lead poisoning",
            "(old enableLeadFromBlocks).")
        .define("pollution.leadFromBlocks", true);

    // --- explosion engine ---
    public static final ForgeConfigSpec.IntValue EXPLOSION_MS_PER_TICK = BUILDER
        .comment("Per-tick millisecond budget for a paced blast's crater pass.")
        .defineInRange("explosion.msPerTick", 50, 1, 10_000);

    public static final ForgeConfigSpec.IntValue EXPLOSION_WORKERS = BUILDER
        .comment("Worker threads for the parallel ray collector; 0 = auto (cores - 1).")
        .defineInRange("explosion.workers", 0, 0, 64);

    public static final ForgeConfigSpec.EnumValue<com.fireflytech.core.api.explosion.RayMode>
        EXPLOSION_RAY_MODE = BUILDER
        .comment("Crater algorithm for non-nuclear paced blasts. Nuclear blasts always use the",
            "column/ring engine.")
        .defineEnum("explosion.rayMode",
            com.fireflytech.core.api.explosion.RayMode.PARALLEL);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_SPHERICAL_CRATER = BUILDER
        .comment("EXPERIMENTAL: use the clean sphere carve for non-nuclear paced blasts.")
        .define("explosion.sphericalCrater", false);

    public static final ForgeConfigSpec.IntValue EXPLOSION_SCHEDULED_RADIUS_THRESHOLD = BUILDER
        .comment("Non-nuclear blasts at or above this radius are paced across ticks; 0 = instant.")
        .defineInRange("explosion.scheduledRadiusThreshold", 24, 0, 1000);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_BLAST_FREEZE = BUILDER
        .comment("Suppress neighbour/fluid ticks around a blast while its crater is being carved.")
        .define("explosion.blastFreeze", true);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_CHUNK_FALLOUT = BUILDER
        .comment("Let paced blasts write the chunk radiation field.")
        .define("explosion.chunkFallout", true);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_FALLOUT_WATER = BUILDER
        .comment("Evaporate water across the blast area (old MK4 pre-pass).")
        .define("explosion.falloutWater", true);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_BALEFIRE_FALLOUT = BUILDER
        .comment("Give the balefire the same aftermath even though its airburst radiation is 0.")
        .define("explosion.balefireFallout", true);

    public static final ForgeConfigSpec.DoubleValue EXPLOSION_BALEFIRE_RADIATION = BUILDER
        .comment("Balefire chunk-field strength per block of radius (old nuke.balefireRadiation).")
        .defineInRange("explosion.balefireRadiation", 10.0D, 0.0D, 1000.0D);

    public static final ForgeConfigSpec.IntValue EXPLOSION_FALLOUT_RANGE = BUILDER
        .comment("Fallout radius factor: rain/shockwave reach radius × 1.25 × this / 100.",
            "0 disables the fallout ring (no rain, no extended field).")
        .defineInRange("explosion.falloutRange", 100, 0, 1000);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_SHOCKWAVE_FRAGILE = BUILDER
        .comment("Run the fragile-block shockwave ring around nuclear craters.")
        .define("explosion.shockwaveFragile", true);

    public static final ForgeConfigSpec.IntValue EXPLOSION_SHOCKWAVE_CHANCE = BUILDER
        .comment("Percent chance for a fragile block to break in the shockwave ring.")
        .defineInRange("explosion.shockwaveChance", 80, 0, 100);

    public static final ForgeConfigSpec.IntValue EXPLOSION_SHOCKWAVE_RANGE = BUILDER
        .comment("Outer shockwave radius; 0 = 1.25 × blast radius (old fallout scale).")
        .defineInRange("explosion.shockwaveRange", 0, 0, 10_000);

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_SHOCKWAVE_FALLBACK_HARDNESS = BUILDER
        .comment("Use hardness to classify fragile blocks when the tag is absent.")
        .define("explosion.shockwaveFallbackHardness", false);

    // --- node networks (N0/N1) ---
    public static final ForgeConfigSpec.IntValue NETWORK_ITEM_TRANSFER_AMOUNT = BUILDER
        .comment("Items moved per item-network transfer (N1).")
        .defineInRange("network.item.transferAmount", 64, 1, 4096);

    public static final ForgeConfigSpec.IntValue NETWORK_ITEM_MAX_ATTEMPTS = BUILDER
        .comment("Receiver attempts per item-network send (N1).")
        .defineInRange("network.item.maxAttempts", 5, 1, 64);

    public static final ForgeConfigSpec.BooleanValue NETWORK_FOREIGN_INTEROP = BUILDER
        .comment("Allow HBM cables/pipes to feed adjacent foreign capabilities (D14).")
        .define("network.foreignInterop", true);

    public static final ForgeConfigSpec.IntValue NETWORK_FLUID_DEFAULT_SPEED = BUILDER
        .comment("Per-tick mB cap used for foreign fluid handlers without an HBM tier.")
        .defineInRange("network.fluid.defaultSpeed", 1_000, 1, 1_000_000);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    // Cached values — read once on (re)load, never re-parsed in hot paths (spec §5.3).
    public static int defaultEnergyCapacity;
    public static int defaultEnergyRate;
    public static boolean radiationEnabled;
    public static boolean radiationChunkField = true;
    public static double radiationNetherAmbient = 0.1D;
    public static boolean contaminationEnabled = true;
    public static boolean explosionEnabled;
    public static boolean pollutionEnabled = true;
    public static double pollutionMultiplier = 3.0D;
    public static double pollutionMobThreshold = 15.0D;
    public static boolean pollutionPoison = true;
    public static boolean pollutionLead = true;
    public static boolean pollutionSoot = true;
    public static boolean pollutionLeadFromBlocks = true;
    public static int explosionMsPerTick = 50;
    public static int explosionWorkers = 0;
    public static com.fireflytech.core.api.explosion.RayMode explosionRayMode =
        com.fireflytech.core.api.explosion.RayMode.PARALLEL;
    public static boolean explosionSphericalCrater = false;
    public static int explosionScheduledRadiusThreshold = 24;
    public static boolean explosionBlastFreeze = true;
    public static boolean explosionChunkFallout = true;
    public static boolean explosionFalloutWater = true;
    public static boolean explosionBalefireFallout = true;
    public static double explosionBalefireRadiation = 10.0D;
    public static int explosionFalloutRange = 100;
    public static boolean explosionShockwaveFragile = true;
    public static int explosionShockwaveChance = 80;
    public static int explosionShockwaveRange = 0;
    public static boolean explosionShockwaveFallbackHardness = false;
    public static int networkItemTransferAmount;
    public static int networkItemMaxAttempts;
    public static boolean networkForeignInterop;
    public static int networkFluidDefaultSpeed;

    @SubscribeEvent
    public static void onLoad(final ModConfigEvent event) {
        defaultEnergyCapacity = DEFAULT_ENERGY_CAPACITY.get();
        defaultEnergyRate = DEFAULT_ENERGY_RATE.get();
        radiationEnabled = RADIATION_ENABLED.get();
        radiationChunkField = RADIATION_CHUNK_FIELD.get();
        radiationNetherAmbient = RADIATION_NETHER_AMBIENT.get();
        contaminationEnabled = CONTAMINATION_ENABLED.get();
        explosionEnabled = EXPLOSION_ENABLED.get();
        pollutionEnabled = POLLUTION_ENABLED.get();
        pollutionMultiplier = POLLUTION_MULTIPLIER.get();
        pollutionMobThreshold = POLLUTION_MOB_THRESHOLD.get();
        pollutionPoison = POLLUTION_POISON.get();
        pollutionLead = POLLUTION_LEAD.get();
        pollutionSoot = POLLUTION_SOOT.get();
        pollutionLeadFromBlocks = POLLUTION_LEAD_FROM_BLOCKS.get();
        explosionMsPerTick = EXPLOSION_MS_PER_TICK.get();
        explosionWorkers = EXPLOSION_WORKERS.get();
        explosionRayMode = EXPLOSION_RAY_MODE.get();
        explosionSphericalCrater = EXPLOSION_SPHERICAL_CRATER.get();
        explosionScheduledRadiusThreshold = EXPLOSION_SCHEDULED_RADIUS_THRESHOLD.get();
        explosionBlastFreeze = EXPLOSION_BLAST_FREEZE.get();
        explosionChunkFallout = EXPLOSION_CHUNK_FALLOUT.get();
        explosionFalloutWater = EXPLOSION_FALLOUT_WATER.get();
        explosionBalefireFallout = EXPLOSION_BALEFIRE_FALLOUT.get();
        explosionBalefireRadiation = EXPLOSION_BALEFIRE_RADIATION.get();
        explosionFalloutRange = EXPLOSION_FALLOUT_RANGE.get();
        explosionShockwaveFragile = EXPLOSION_SHOCKWAVE_FRAGILE.get();
        explosionShockwaveChance = EXPLOSION_SHOCKWAVE_CHANCE.get();
        explosionShockwaveRange = EXPLOSION_SHOCKWAVE_RANGE.get();
        explosionShockwaveFallbackHardness = EXPLOSION_SHOCKWAVE_FALLBACK_HARDNESS.get();
        networkItemTransferAmount = NETWORK_ITEM_TRANSFER_AMOUNT.get();
        networkItemMaxAttempts = NETWORK_ITEM_MAX_ATTEMPTS.get();
        networkForeignInterop = NETWORK_FOREIGN_INTEROP.get();
        networkFluidDefaultSpeed = NETWORK_FLUID_DEFAULT_SPEED.get();
    }
}
