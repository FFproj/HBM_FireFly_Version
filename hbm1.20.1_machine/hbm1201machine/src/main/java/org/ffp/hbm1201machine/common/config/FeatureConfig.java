package org.ffp.hbm1201machine.common.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.ffp.hbm1201machine.Hbm1201machine;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Modpack feature gates (分析/1030).
 *
 * <p>Forge loads registries before configs: {@code LOAD_REGISTRIES} is a GATHER-phase state and
 * {@code CONFIG_LOAD} a LOAD-phase state (see {@code ForgeStatesProvider}/{@code
 * ModStateProvider}), so a {@link ForgeConfigSpec} value cannot gate {@code DeferredRegister}
 * entries. These switches therefore gate <em>behaviour</em>, recipes and world generation, never
 * registration: turning a feature off leaves its blocks/items registered, so existing worlds and
 * datapacks keep resolving. This also matches the old mod, whose config only switched behaviour
 * (e.g. {@code enableMeteorStrikes}, {@code enableVirus}).</p>
 *
 * <p>Server-authoritative and synced to clients (SERVER config), like {@code NuclearConfig}.
 * Registered as {@code hbm1201machine-features.toml} so the existing
 * {@code hbm1201machine-server.toml} (nuclear tuning) keeps its file.</p>
 */
@Mod.EventBusSubscriber(modid = Hbm1201machine.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FeatureConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    // --- cross-cutting systems -------------------------------------------------
    public static final ForgeConfigSpec.BooleanValue GAS_HAZARDS = BUILDER
        .comment("Gas clouds (chlorine, coal, asbestos, monoxide, radon tomb, flammable and",
            "explosive): spread, dissipation, entity effects and combustion. Existing clouds",
            "are removed on their next random tick; vents stop emitting.")
        .define("systems.gasHazards", true);

    public static final ForgeConfigSpec.BooleanValue METEORS = BUILDER
        .comment("Meteor impacts and the /hbm meteor command. Meteors already in flight are",
            "discarded without exploding when this is off.")
        .define("systems.meteors", true);

    // World generation flags live in WorldgenConfig (COMMON) because the TerraBlender region
    // is registered during common setup, before per-world SERVER configs exist.

    // --- content visibility / per-machine switches ----------------------------
    public static final ForgeConfigSpec.BooleanValue MODULE_RESOURCE = BUILDER
        .comment("Hide hbm1201resource items/blocks (ores, materials, resource tools) from the",
            "creative tabs, JEI info pages and JEI catalysts. Content stays registered, so",
            "existing worlds keep resolving. World generation is controlled by worldgen.ores.")
        .define("modules.resource", true);

    public static final ForgeConfigSpec.BooleanValue MODULE_NUCLEAR = BUILDER
        .comment("Hide hbm1201nuclear items/blocks and stop the first-party nuclear machines",
            "(reactors, breeder, ZIRNOX, PUREX, SILEX, isotope centrifuge, waste drum, RTG family)",
            "from ticking, plus hide them from the creative tabs/JEI info/catalysts.",
            "Radiation and blast behaviour remain controlled by the core master switches;",
            "content is never unregistered.")
        .define("modules.nuclear", true);

    public static final ForgeConfigSpec.BooleanValue MODULE_INDUSTRY = BUILDER
        .comment("Hide the first-party industry machines (everything in the machine registry that",
            "is neither space nor nuclear) and stop them from ticking. Space machines keep",
            "working, but space features that need industry blocks (radar, drive enclosure)",
            "will not function. Content is never unregistered.")
        .define("modules.industry", true);

    public static final ForgeConfigSpec.BooleanValue MODULE_DECORATION = BUILDER
        .comment("Hide decorative blocks/items (concrete, bricks, lightstone, doors, ladders,",
            "lamps, spotlights, scaffolding, pipes' decorative covers, etc.) from the creative",
            "tabs, JEI and their recipes. Purely cosmetic; no behaviour is disabled.")
        .define("modules.decoration", true);

    public static final ForgeConfigSpec.BooleanValue MODULE_WORLD = BUILDER
        .comment("Hide world/biome surface content: meteor blocks and bricks, No Man's Land",
            "waste/sellafield/impact blocks. World generation is controlled by the separate",
            "WorldgenConfig (worldgen.ores/meteorImpacts/nmlBiome).")
        .define("modules.world", true);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_MACHINES = BUILDER
        .comment("Machine ids (registry paths, e.g. machine_centrifuge) that stay registered but",
            "stop ticking and are hidden from the creative tabs, JEI info pages and catalysts.",
            "Recipes are not removed; existing worlds keep their machines as inert blocks.")
        .defineList("content.disabledMachines", List.<String>of(),
            o -> o instanceof String s && !s.isBlank());

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_ITEMS = BUILDER
        .comment("Item ids hidden from the creative tabs, JEI info pages and catalysts. Accepts",
            "\"namespace:path\" or a bare path. Visibility only: the item stays registered for",
            "existing worlds and datapacks.")
        .defineList("content.disabledItems", List.<String>of(),
            o -> o instanceof String s && !s.isBlank());

    // --- space / orbital domain ------------------------------------------------
    // Mirrors the module boundary agreed in 分析/1031: Soyuz launch stack, satellites, asteroid
    // (miner) cargo and science data. The missile launch table is NOT part of this domain; it
    // belongs to the missile system, despite both being "rockets" in game.
    public static final ForgeConfigSpec.BooleanValue SPACE_ENABLED = BUILDER
        .comment("Master switch for the orbital domain: satellite ticking, satellite commands,",
            "the Soyuz launch stack and the miner/satellite dock cargo loop.")
        .define("space.enabled", true);

    public static final ForgeConfigSpec.BooleanValue SPACE_SOYUZ = BUILDER
        .comment("Soyuz launch stack: soyuz_launcher countdown/lift-off, EntitySoyuz, capsule",
            "delivery and the required launch-pad structure (struct_soyuz_core).")
        .define("space.soyuz", true);

    public static final ForgeConfigSpec.BooleanValue SPACE_SATELLITES = BUILDER
        .comment("Satellites and ground stations: satellite ticking, /hbm satellite, satlink,",
            "mapper/scanner/radar/detector/relay and the satellite items.")
        .define("space.satellites", true);

    public static final ForgeConfigSpec.BooleanValue SPACE_MINING = BUILDER
        .comment("Asteroid mining loop: sat_miner / sat_lunar_miner cargo, EntityMinerRocket",
            "delivery and sat_dock unloading. Requires space.satellites.")
        .define("space.mining", true);

    public static final ForgeConfigSpec.BooleanValue SPACE_SCIENCE = BUILDER
        .comment("Science satellite data production (empty disk -> raw flight data) and the",
            "drive enclosure hand-off. Requires space.satellites.")
        .define("space.science", true);

    public static final ForgeConfigSpec.BooleanValue SPACE_STRIKES = BUILDER
        .comment("Orbital strike actions: the laser satellite's surface strike. Other satellite",
            "commands (survey, teleport, mapping) stay available. Requires space.satellites.")
        .define("space.strikes", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    // Cached values; refreshed on every (re)load. Defaults are the shipped behaviour.
    public static boolean gasHazards = true;
    public static boolean meteors = true;
    public static boolean moduleResource = true;
    public static boolean moduleNuclear = true;
    public static boolean moduleIndustry = true;
    public static boolean moduleDecoration = true;
    public static boolean moduleWorld = true;
    public static boolean spaceEnabled = true;
    public static boolean spaceSoyuz = true;
    public static boolean spaceSatellites = true;
    public static boolean spaceMining = true;
    public static boolean spaceScience = true;
    public static boolean spaceStrikes = true;

    /** Machine ids that stay registered but stop ticking. */
    private static final Set<String> DISABLED_MACHINE_IDS = new HashSet<>();
    /** Item ids ("namespace:path" or bare path) hidden from creative/JEI. */
    private static final Set<String> DISABLED_ITEM_IDS = new HashSet<>();

    /**
     * Nuclear machines live in the shared {@code hbm1201machine} namespace (the old mod merged
     * its modules), so the module flag needs an explicit id set. Ambiguous processing machines
     * (e.g. the arc furnace) stay in industry.
     */
    private static final Set<String> NUCLEAR_MACHINES = Set.of(
        "machine_centrifuge", "machine_cyclotron", "machine_exposure_chamber", "machine_purex",
        "machine_silex", "machine_waste_drum", "machine_zirnox", "machine_zirnox_destroyed",
        "machine_reactor_small", "machine_reactor_breeding", "machine_radiolysis",
        "machine_radgen", "machine_rtg_grey", "machine_rtg_furnace", "machine_difurnace_rtg");

    /** Machine registry ids that belong to the space domain instead of industry. */
    private static final Set<String> SPACE_MACHINES = Set.of(
        "soyuz_launcher", "soyuz_capsule", "struct_soyuz_core", "sat_dock",
        "machine_satlink", "machine_satlinker");

    /** Lazily built from the machine registry so this class has no init-order dependency. */
    private static Set<String> industryMachines;

    private FeatureConfig() {
    }

    private static Set<String> industryMachines() {
        if (industryMachines == null) {
            Set<String> out = new HashSet<>();
            for (org.ffp.hbm1201machine.common.init.MachineDef def
                    : org.ffp.hbm1201machine.common.init.MachineRegistry.ALL) {
                out.add(def.name());
            }
            out.removeAll(SPACE_MACHINES);
            out.removeAll(NUCLEAR_MACHINES);
            industryMachines = out;
        }
        return industryMachines;
    }

    // --- effective flags (parent AND child) ------------------------------------

    public static boolean gasHazardsEnabled() {
        return gasHazards;
    }

    public static boolean meteorsEnabled() {
        return meteors;
    }

    public static boolean soyuzEnabled() {
        return spaceEnabled && spaceSoyuz;
    }

    public static boolean satellitesEnabled() {
        return spaceEnabled && spaceSatellites;
    }

    public static boolean miningEnabled() {
        return satellitesEnabled() && spaceMining;
    }

    public static boolean scienceEnabled() {
        return satellitesEnabled() && spaceScience;
    }

    public static boolean strikesEnabled() {
        return satellitesEnabled() && spaceStrikes;
    }

    // --- machine switches ------------------------------------------------------

    /** Whether the machine should tick (blacklist or a disabled module). */
    public static boolean isMachineActive(String id) {
        if (DISABLED_MACHINE_IDS.contains(id)) return false;
        if (!moduleNuclear && NUCLEAR_MACHINES.contains(id)) return false;
        if (!moduleIndustry && industryMachines().contains(id)) return false;
        return true;
    }

    /** True for the nuclear machine ids (used by the creative tab split). */
    public static boolean isNuclearMachine(String id) {
        return NUCLEAR_MACHINES.contains(id);
    }

    public static boolean isMachineDisabled(String id) {
        return DISABLED_MACHINE_IDS.contains(id);
    }

    public static int disabledMachineCount() {
        return DISABLED_MACHINE_IDS.size();
    }

    public static int disabledItemCount() {
        return DISABLED_ITEM_IDS.size();
    }

    // --- creative / JEI visibility --------------------------------------------

    public static boolean isCreativeVisible(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null || isIdVisible(key.getNamespace(), key.getPath());
    }

    /** Wrap a creative tab output so disabled content never reaches the tab list. */
    public static CreativeModeTab.Output filterCreative(CreativeModeTab.Output delegate) {
        return (stack, visibility) -> {
            if (isCreativeVisible(stack)) delegate.accept(stack, visibility);
        };
    }

    public static boolean isIdVisible(String namespace, String path) {
        if (DISABLED_MACHINE_IDS.contains(path)) return false;
        if (DISABLED_ITEM_IDS.contains(namespace + ":" + path)
            || DISABLED_ITEM_IDS.contains(path)) return false;
        if (isSpaceHidden(path)) return false;
        if (!moduleResource && "hbm1201resource".equals(namespace)) return false;
        if (!moduleNuclear && ("hbm1201nuclear".equals(namespace)
            || NUCLEAR_MACHINES.contains(path))) return false;
        if (!moduleDecoration && isDecorationPath(path)) return false;
        if (!moduleWorld && isWorldPath(path)) return false;
        if (!moduleIndustry && industryMachines().contains(path)) return false;
        return true;
    }

    /**
     * Cosmetic families. Prefix-based on purpose: the port split the old meta-variants into one
     * registry id per block, so every concrete/brick/lightstone/door variant shares a prefix.
     */
    private static boolean isDecorationPath(String path) {
        if (path.equals("pole_satellite_receiver")) return false;
        return path.startsWith("deco_")
            || path.startsWith("concrete_")
            || path.startsWith("platemetal_")
            || path.startsWith("brick_")
            || path.startsWith("lightstone_")
            || path.startsWith("door_")
            || path.startsWith("lamp_")
            || path.startsWith("reinforced_lamp")
            || path.startsWith("spotlight_")
            || path.startsWith("glass_")
            || path.startsWith("reinforced_glass")
            || path.startsWith("scaffold_")
            || path.startsWith("ladder_")
            || path.startsWith("large_door_")
            || path.startsWith("large_hatch_")
            || path.startsWith("seal_")
            || path.startsWith("pole_")
            || path.startsWith("mush_")
            || path.startsWith("grate")
            || path.startsWith("steel_grate")
            || path.startsWith("vinyl")
            || path.startsWith("fence_")
            || path.equals("chain")
            || path.equals("spikes")
            || path.startsWith("lantern")
            || path.startsWith("trapdoor_")
            || path.equals("filing_cabinet");
    }

    /** World/biome surface content: meteor blocks and the No Man's Land waste family. */
    private static boolean isWorldPath(String path) {
        return path.equals("stone_porous")
            || path.startsWith("block_meteor")
            || path.startsWith("meteor_brick")
            || path.equals("meteor_polished")
            || path.startsWith("meteor_pillar")
            || path.startsWith("meteor_battery")
            || path.startsWith("waste_")
            || path.startsWith("sellafield_")
            || path.equals("impact_dirt");
    }

    private static boolean isSpaceHidden(String path) {
        boolean spacePath = path.startsWith("sat_")
            || path.startsWith("soyuz_")
            || path.startsWith("struct_soyuz")
            || path.startsWith("missile_soyuz")
            || path.startsWith("machine_satlink")
            || path.equals("pole_satellite_receiver")
            || path.equals("struct_launcher")
            || path.equals("struct_scaffold");
        if (!spacePath) return false;
        if (!spaceEnabled) return true;
        if (path.equals("sat_miner") || path.equals("sat_lunar_miner")) return !miningEnabled();
        if (path.equals("sat_science")) return !scienceEnabled();
        if (path.equals("sat_laser")) return !strikesEnabled();
        if (path.startsWith("sat_") || path.startsWith("machine_satlink")
            || path.equals("pole_satellite_receiver")) return !satellitesEnabled();
        return !soyuzEnabled();
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        gasHazards = GAS_HAZARDS.get();
        meteors = METEORS.get();
        moduleResource = MODULE_RESOURCE.get();
        moduleNuclear = MODULE_NUCLEAR.get();
        moduleIndustry = MODULE_INDUSTRY.get();
        moduleDecoration = MODULE_DECORATION.get();
        moduleWorld = MODULE_WORLD.get();
        DISABLED_MACHINE_IDS.clear();
        for (String id : DISABLED_MACHINES.get()) {
            if (!id.isBlank()) DISABLED_MACHINE_IDS.add(id.trim());
        }
        DISABLED_ITEM_IDS.clear();
        for (String id : DISABLED_ITEMS.get()) {
            if (!id.isBlank()) DISABLED_ITEM_IDS.add(id.trim());
        }
        spaceEnabled = SPACE_ENABLED.get();
        spaceSoyuz = SPACE_SOYUZ.get();
        spaceSatellites = SPACE_SATELLITES.get();
        spaceMining = SPACE_MINING.get();
        spaceScience = SPACE_SCIENCE.get();
        spaceStrikes = SPACE_STRIKES.get();
    }
}
