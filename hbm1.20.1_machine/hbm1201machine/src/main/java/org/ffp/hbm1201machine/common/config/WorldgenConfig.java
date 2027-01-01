package org.ffp.hbm1201machine.common.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.ffp.hbm1201machine.Hbm1201machine;

/**
 * World-generation gates (分析/1032).
 *
 * <p>COMMON, not SERVER: the TerraBlender No Man's Land region is registered during
 * {@code FMLCommonSetupEvent}, which runs before per-world SERVER configs are loaded (those
 * live in {@code <world>/serverconfig} and need a chosen world). COMMON configs load in the
 * earlier CONFIG_LOAD state and are available from common setup onwards. Worldgen is
 * server-side only, so no client sync is needed.</p>
 *
 * <p>Ore and meteor-impact features use the gated biome modifier codec; the NML flag gates the
 * TerraBlender region registration. All flags apply to chunks generated after the next server
 * start.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WorldgenConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue ORES = BUILDER
        .comment("Generate the resource module's ore veins, depth clusters and geysers (the 68",
            "biome modifiers under hbm1201resource). Existing chunks are untouched.")
        .define("worldgen.ores", true);

    public static final ForgeConfigSpec.BooleanValue METEOR_IMPACTS = BUILDER
        .comment("Generate meteor impact craters as a surface feature. The falling-meteor",
            "event/command is governed by systems.meteors in the SERVER feature config.")
        .define("worldgen.meteorImpacts", true);

    public static final ForgeConfigSpec.BooleanValue NML_BIOME = BUILDER
        .comment("Inject the TerraBlender No Man's Land biome into the overworld. Turning this",
            "off leaves the biome datapack registered but unreachable from the overworld biome",
            "source; existing NML chunks keep their blocks.")
        .define("worldgen.nmlBiome", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static boolean ores = true;
    public static boolean meteorImpacts = true;
    public static boolean nmlBiome = true;

    private WorldgenConfig() {
    }

    public static boolean nmlBiomeEnabled() {
        return nmlBiome;
    }

    /** Flag lookup used by the gated biome modifier codec. */
    public static boolean enabled(String flag) {
        return switch (flag) {
            case "ores" -> ores;
            case "meteorImpacts" -> meteorImpacts;
            default -> true;
        };
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        ores = ORES.get();
        meteorImpacts = METEOR_IMPACTS.get();
        nmlBiome = NML_BIOME.get();
    }
}
