package org.ffp.hbm1201resource.common.init;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.block.BedrockOreBlock;
import org.ffp.hbm1201resource.common.block.GeysirBlock;
import org.ffp.hbm1201resource.common.block.MaterialBlock;
import org.ffp.hbm1201resource.common.block.OreBlock;
import org.ffp.hbm1201resource.common.material.MaterialData;
import org.ffp.hbm1201resource.common.material.MaterialInfo;
import org.ffp.hbm1201resource.common.ore.DeepslateOreData;
import org.ffp.hbm1201resource.common.ore.OreData;

import java.util.LinkedHashMap;
import java.util.Map;

/** Block registry for the resource module. */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, Hbm1201resource.MODID);

    private static BlockBehaviour.Properties ore() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE);
    }

    /** Drops {@code raw_uranium} via its loot table (data/hbm1201resource/loot_tables/blocks/uranium_ore.json). */
    public static final RegistryObject<Block> URANIUM_ORE = BLOCKS.register("uranium_ore", () -> new Block(ore()));

    /** Drops {@code raw_thorium} via its loot table. */
    public static final RegistryObject<Block> THORIUM_ORE = BLOCKS.register("thorium_ore", () -> new Block(ore()));

    /**
     * 1097 save-migration shell for the removed 1073 ore_bedrock deposit block. Never generated,
     * no item/creative entry; loads old chunks and converts itself to vanilla bedrock next tick.
     */
    public static final RegistryObject<Block> BEDROCK_ORE = BLOCKS.register("ore_bedrock",
        () -> new BedrockOreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(-1.0f, 3_600_000.0f).sound(SoundType.STONE).noLootTable()));

    /** Generated material storage blocks, id {@code block_<material>}. */
    public static final Map<String, RegistryObject<Block>> MATERIAL_BLOCKS = new LinkedHashMap<>();

    /** Legacy decorative/elemental blocks that are not part of MaterialData. */
    public static final Map<String, RegistryObject<Block>> LEGACY_BLOCKS = new LinkedHashMap<>();

    // 1090: behavior-restored legacy blocks (registered here so block entities can reference them).
    public static final RegistryObject<Block> DUNGEON_CHAIN = BLOCKS.register("dungeon_chain",
        () -> new org.ffp.hbm1201resource.common.block.DungeonChainBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.25f, 2.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()
                .isViewBlocking((state, level, pos) -> false)));
    public static final RegistryObject<Block> RAD_ABSORBER = BLOCKS.register("rad_absorber",
        () -> new org.ffp.hbm1201resource.common.block.RadAbsorberBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL)));
    /** 1093: CE absorber tiers red 10 / green 100 / pink 10000 RAD/s. */
    public static final RegistryObject<Block> RAD_ABSORBER_RED = BLOCKS.register("rad_absorber_red",
        () -> new org.ffp.hbm1201resource.common.block.RadAbsorberBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL), 10.0F));
    public static final RegistryObject<Block> RAD_ABSORBER_GREEN = BLOCKS.register("rad_absorber_green",
        () -> new org.ffp.hbm1201resource.common.block.RadAbsorberBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL), 100.0F));
    public static final RegistryObject<Block> RAD_ABSORBER_PINK = BLOCKS.register("rad_absorber_pink",
        () -> new org.ffp.hbm1201resource.common.block.RadAbsorberBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL), 10_000.0F));
    public static final RegistryObject<Block> TESLA = BLOCKS.register("tesla",
        () -> new org.ffp.hbm1201resource.common.block.TeslaBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final RegistryObject<Block> DRONE_WAYPOINT = BLOCKS.register("drone_waypoint",
        () -> new org.ffp.hbm1201resource.common.block.DroneWaypointBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.1f, 10.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()
                .isViewBlocking((state, level, pos) -> false)));

    static {
        for (MaterialInfo info : MaterialData.ALL) {
            if (!info.has(com.fireflytech.core.api.material.MaterialShape.BLOCK)) continue;
            String id = "block_" + info.id();
            MATERIAL_BLOCKS.put(id, BLOCKS.register(id,
                () -> new MaterialBlock(ore().mapColor(MapColor.METAL), info)));
        }
        legacyBlock("block_red_copper", MapColor.COLOR_ORANGE, SoundType.METAL, 5.0f, 10.0f);
        legacyBlock("block_white_phosphorus", MapColor.QUARTZ, SoundType.STONE, 2.0f, 5.0f);
        legacyBlock("block_red_phosphorus", MapColor.COLOR_RED, SoundType.STONE, 2.0f, 5.0f);
        legacyBlock("block_yellowcake", MapColor.SAND, SoundType.SAND, 3.0f, 5.0f);
        legacyBlock("block_trinitite", MapColor.COLOR_BROWN, SoundType.GLASS, 0.5f, 1.0f);
        legacyBlock("block_magnetized_tungsten", MapColor.COLOR_GRAY, SoundType.METAL, 5.0f, 10.0f);
        legacyBlock("block_dura_steel", MapColor.COLOR_GRAY, SoundType.METAL, 5.0f, 10.0f);
        legacyFalling("block_electrical_scrap", MapColor.METAL, SoundType.METAL, 2.5f, 5.0f);
        // Gravity world blocks (quartz/obsidian/oil sand/stone variants).
        legacyFalling("gravel_obsidian", MapColor.COLOR_BLACK, SoundType.GRAVEL, 5.0f, 20.0f);
        legacyFalling("moon_turf", MapColor.COLOR_GRAY, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_dirty", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_dirty_red", MapColor.COLOR_ORANGE, SoundType.SAND, 0.5f, 0.5f);
        // 1062: legacy sand_mix variants, diamond gravel, boxcar, rebar / reinforced concrete.
        legacyFalling("sand_mix_boron", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_mix_lead", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_mix_uranium", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_mix_polonium", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("sand_mix_quartz", MapColor.SAND, SoundType.SAND, 0.5f, 0.5f);
        legacyFalling("gravel_diamond", MapColor.SAND, SoundType.GRAVEL, 0.6f, 0.6f);
        legacyBlock("boxcar", MapColor.METAL, SoundType.METAL, 10.0f, 10.0f);
        legacyBlock("rebar", MapColor.METAL, SoundType.METAL, 15.0f, 20.0f);
        legacyFalling("stone_cracked", MapColor.STONE, SoundType.STONE, 5.0f, 10.0f);
        // CMB steel tiles and tektite (old decorative/sand blocks).
        legacyBlock("cmb_brick", MapColor.COLOR_BLACK, SoundType.METAL, 25.0f, 5000.0f);
        legacyBlock("cmb_brick_reinforced", MapColor.COLOR_BLACK, SoundType.METAL, 25.0f, 50000.0f);
        legacyBlock("tektite", MapColor.COLOR_BLACK, SoundType.SAND, 0.5f, 0.5f);
        // Nuclear waste storage blocks (the vitrified one is also valid mushroom soil).
        legacyBlock("block_waste", MapColor.COLOR_GREEN, SoundType.STONE, 5.0f, 10.0f);
        legacyBlock("block_waste_painted", MapColor.COLOR_GREEN, SoundType.STONE, 5.0f, 10.0f);
        legacyBlock("block_waste_vitrified", MapColor.COLOR_BROWN, SoundType.STONE, 5.0f, 10.0f);
        // L18: porous stone (old BlockPorous) and the two material storage blocks.
        legacyBlock("stone_porous", MapColor.STONE, SoundType.STONE, 1.5f, 30.0f);
        legacyBlock("block_smore", MapColor.STONE, SoundType.STONE, 15.0f, 600.0f);
        legacyPillar("block_insulator", MapColor.COLOR_LIGHT_GRAY, SoundType.WOOL, 5.0f, 10.0f);
        // 1084: old ash_digamma (falling ash) and dungeon_chain (decorative chain).
        legacyFalling("ash_digamma", MapColor.SAND, SoundType.SAND, 0.5f, 150.0f);
        LEGACY_BLOCKS.put("dungeon_chain", DUNGEON_CHAIN);
        // 1086/1090: legacy blocks whose behaviour was restored in 1090.
        LEGACY_BLOCKS.put("rad_absorber", RAD_ABSORBER);
        LEGACY_BLOCKS.put("rad_absorber_red", RAD_ABSORBER_RED);
        LEGACY_BLOCKS.put("rad_absorber_green", RAD_ABSORBER_GREEN);
        LEGACY_BLOCKS.put("rad_absorber_pink", RAD_ABSORBER_PINK);
        LEGACY_BLOCKS.put("tesla", TESLA);
        LEGACY_BLOCKS.put("drone_waypoint", DRONE_WAYPOINT);
    }

    private static void legacyPillar(String id, MapColor color, SoundType sound,
                                     float hardness, float resistance) {
        LEGACY_BLOCKS.put(id, BLOCKS.register(id, () -> new RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(color).strength(hardness, resistance)
                .requiresCorrectToolForDrops().sound(sound))));
    }

    private static void legacyBlock(String id, MapColor color, SoundType sound,
                                    float hardness, float resistance) {
        LEGACY_BLOCKS.put(id, BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(color).strength(hardness, resistance).requiresCorrectToolForDrops()
            .sound(sound))));
    }

    private static void legacyFalling(String id, MapColor color, SoundType sound,
                                      float hardness, float resistance) {
        LEGACY_BLOCKS.put(id, BLOCKS.register(id, () -> new FallingBlock(
            BlockBehaviour.Properties.of().mapColor(color).strength(hardness, resistance)
                .sound(sound))));
    }

    /**
     * Drill pipe placed by the oil drills (old {@code BlockNoDrop}): no loot table, so it drops
     * nothing when broken.
     */
    public static final RegistryObject<Block> OIL_PIPE = BLOCKS.register("oil_pipe",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0f, 10.0f).sound(SoundType.METAL).noOcclusion()));

    /** F10: old {@code brick_fire} building block (4 firebricks <-> 1 block, 1.0.27). */
    public static final RegistryObject<Block> BRICK_FIRE = BLOCKS.register("brick_fire",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(5.0f, 10.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // --- soyuz launch-pad structure blocks (2026-11-09 prep) --------------------------------
    /** Old {@code concrete}: the launch-pad floor material. */
    public static final RegistryObject<Block> CONCRETE = BLOCKS.register("concrete",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(5.0f, 10.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    /** Old {@code concrete_smooth} (radiation-resistant concrete). */
    public static final RegistryObject<Block> CONCRETE_SMOOTH = BLOCKS.register("concrete_smooth",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(15.0f, 20.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    /** Old {@code struct_launcher}: launch-pad component block. */
    public static final RegistryObject<Block> STRUCT_LAUNCHER = BLOCKS.register("struct_launcher",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0f, 10.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    /** Old {@code struct_scaffold}: launch-pad tower scaffold. */
    public static final RegistryObject<Block> STRUCT_SCAFFOLD = BLOCKS.register("struct_scaffold",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(5.0f, 10.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));

    // --- M4 legacy host stones for gneiss/depth ores ---
    public static final RegistryObject<Block> STONE_GNEISS = BLOCKS.register("stone_gneiss",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(1.5f, 10.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> STONE_DEPTH = BLOCKS.register("stone_depth",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(-1.0f, 3_600_000.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> STONE_DEPTH_NETHER = BLOCKS.register("stone_depth_nether",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.NETHER)
            .strength(-1.0f, 3_600_000.0f).sound(SoundType.STONE)));

    /** Ported legacy {@code ore_*} blocks (generic block, self-drop). */
    public static final Map<String, RegistryObject<Block>> ORES = new LinkedHashMap<>();
    /** CE-style deepslate twins ({@code ore_<mat>_deepslate}); hardness is x1.5 of the stone ore. */
    public static final Map<String, RegistryObject<Block>> DEEPSLATE_ORES = new LinkedHashMap<>();

    static {
        for (OreData.OreInfo ore : OreData.ALL) {
            ORES.put(ore.id(), BLOCKS.register(ore.id(),
                () -> new OreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(ore.hardness(), ore.resistance())
                    .sound(SoundType.STONE), ore.id())));
        }
        for (DeepslateOreData.Info info : DeepslateOreData.ALL) {
            DEEPSLATE_ORES.put(info.id(), BLOCKS.register(info.id(),
                () -> new OreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(info.hardness(), info.resistance())
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE), info.id())));
        }
    }

    /**
     * Old {@code stone_resource} LIMESTONE meta variant (hardness 5 / resistance 10). The port
     * already had {@code powder_limestone}; the block itself is registered here for the ecology
     * registration batch (851). World generation follows in the ecology/generation batch.
     */
    public static final RegistryObject<Block> LIMESTONE = BLOCKS.register("limestone",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(5.0f, 10.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // --- old surface ore clusters (BlockCluster) ------------------------------------------
    public static final RegistryObject<Block> CLUSTER_IRON = BLOCKS.register("cluster_iron",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(5.0f, 15.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CLUSTER_TITANIUM =
        BLOCKS.register("cluster_titanium", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CLUSTER_ALUMINIUM =
        BLOCKS.register("cluster_aluminium", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CLUSTER_COPPER =
        BLOCKS.register("cluster_copper", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // Old BlockDepthOre variants. The old depth-rock tool is not ported, so these are
    // breakable (the original was unbreakable without that tool).
    public static final RegistryObject<Block> CLUSTER_DEPTH_IRON =
        BLOCKS.register("cluster_depth_iron", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CLUSTER_DEPTH_TITANIUM =
        BLOCKS.register("cluster_depth_titanium", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CLUSTER_DEPTH_TUNGSTEN =
        BLOCKS.register("cluster_depth_tungsten", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(5.0f, 15.0f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // --- old geysers (BlockGeysir + Geyser feature) -------------------------------------
    public static final RegistryObject<Block> GEYSIR_CHLORINE =
        BLOCKS.register("geysir_chlorine", () -> new GeysirBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(5.0F).sound(SoundType.STONE).randomTicks(), false));
    public static final RegistryObject<Block> GEYSIR_NETHER =
        BLOCKS.register("geysir_nether", () -> new GeysirBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.NETHER)
                .strength(2.0F).lightLevel(state -> 15).sound(SoundType.STONE)
                .randomTicks(), true));

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
