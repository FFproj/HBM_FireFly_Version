package org.ffp.hbm1201resource.common.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.ffp.hbm1201resource.common.fluid.FluidData;
import org.ffp.hbm1201resource.common.fluid.FluidInfo;
import org.ffp.hbm1201resource.common.item.BedrockOreBaseItem;
import org.ffp.hbm1201resource.common.item.BedrockOreGradedItem;
import org.ffp.hbm1201resource.common.item.DuctTapeItem;
import org.ffp.hbm1201resource.common.item.InfiniteFluidBarrelItem;
import org.ffp.hbm1201resource.common.item.LegacyToolItem;
import org.ffp.hbm1201resource.common.item.WrenchItem;
import org.ffp.hbm1201resource.common.item.LegacyArcElectrodeData;
import org.ffp.hbm1201resource.common.item.LegacyArcElectrodeItem;
import org.ffp.hbm1201resource.common.item.LegacyBatteryData;
import org.ffp.hbm1201resource.common.item.LegacyBatteryItem;
import org.ffp.hbm1201resource.common.item.LegacyBladesItem;
import org.ffp.hbm1201resource.common.item.LegacyBurntElectrodeItem;
import org.ffp.hbm1201resource.common.item.LegacyCellItem;
import org.ffp.hbm1201resource.common.item.LegacyDrillData;
import org.ffp.hbm1201resource.common.item.LegacyDrillbitItem;
import org.ffp.hbm1201resource.common.item.LegacyItem;
import org.ffp.hbm1201resource.common.item.LegacyItemData;
import org.ffp.hbm1201resource.common.item.LegacyM2ItemData;
import org.ffp.hbm1201resource.common.item.LegacyM5ItemData;
import org.ffp.hbm1201resource.common.item.LegacyStampData;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.ffp.hbm1201resource.common.item.LegacyUpgradeData;
import org.ffp.hbm1201resource.common.item.LegacyUpgradeItem;
import org.ffp.hbm1201resource.common.item.MaterialItem;
import org.ffp.hbm1201resource.common.item.Mold;
import org.ffp.hbm1201resource.common.item.MoldItem;
import org.ffp.hbm1201resource.common.item.ResourceFluidContainerItem;
import org.ffp.hbm1201resource.common.item.ScrapItem;
import org.ffp.hbm1201resource.common.material.MaterialData;
import org.ffp.hbm1201resource.common.material.MaterialInfo;
import com.fireflytech.core.api.material.MaterialShape;
import org.ffp.hbm1201resource.common.ore.OreData;

import java.util.LinkedHashMap;
import java.util.Map;

/** Item registry for the resource module. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, Hbm1201resource.MODID);

    private static Item.Properties basic() {
        return new Item.Properties();
    }

    private static void registerFood(String id, int nutrition, float saturation, boolean always) {
        FOODS.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .LegacyFoodItem(id, nutrition, saturation, always, java.util.List.of())));
    }

    private static void registerSpecialFood(String id,
                                            org.ffp.hbm1201resource.common.item
                                                .SpecialFoodItem.Kind kind) {
        SPECIAL_FOODS.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .SpecialFoodItem(kind)));
    }

    private static void registerConserve(String type, int nutrition, float saturation) {
        String id = "canned_" + type;
        CONSERVES.put(type, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .ConserveItem(type, nutrition, saturation)));
    }

    private static void registerMedical(String id,
                                        org.ffp.hbm1201resource.common.item.MedicalItem.Kind kind) {
        MEDICAL.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .MedicalItem(kind)));
    }

    // --- materials (raw ore -> dust -> ingot) ---
    public static final RegistryObject<Item> RAW_URANIUM = ITEMS.register("raw_uranium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_THORIUM = ITEMS.register("raw_thorium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_ALUMINIUM = ITEMS.register("raw_aluminium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_BERYLLIUM = ITEMS.register("raw_beryllium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_COBALT = ITEMS.register("raw_cobalt", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_LEAD = ITEMS.register("raw_lead", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_LITHIUM = ITEMS.register("raw_lithium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_PLUTONIUM = ITEMS.register("raw_plutonium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_SCHRABIDIUM = ITEMS.register("raw_schrabidium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_TITANIUM = ITEMS.register("raw_titanium", () -> new Item(basic()));
    public static final RegistryObject<Item> RAW_TUNGSTEN = ITEMS.register("raw_tungsten", () -> new Item(basic()));
    public static final RegistryObject<Item> DUST_URANIUM = ITEMS.register("dust_uranium", () -> new Item(basic()));
    public static final RegistryObject<Item> DUST_THORIUM = ITEMS.register("dust_thorium", () -> new Item(basic()));
    // Old HBM has explicit ingots even though the material autogen does not include INGOT.
    public static final RegistryObject<Item> INGOT_URANIUM = ITEMS.register("ingot_uranium", () -> new Item(basic()));
    public static final RegistryObject<Item> INGOT_THORIUM = ITEMS.register("ingot_thorium", () -> new Item(basic()));
    /** Old {@code lithium} item used as an ICF press solid fuel (the old material is an ingot). */
    public static final RegistryObject<Item> LITHIUM = ITEMS.register("lithium",
        () -> new LegacyItem(basic(), "lithium"));

    // --- base materials (plates/wires/alloys, feed the machine module) ---
    public static final RegistryObject<Item> STEEL_INGOT = ITEMS.register("steel_ingot", () -> new Item(basic()));
    public static final RegistryObject<Item> STEEL_PLATE = ITEMS.register("steel_plate", () -> new Item(basic()));
    public static final RegistryObject<Item> IRON_PLATE = ITEMS.register("iron_plate", () -> new Item(basic()));
    public static final RegistryObject<Item> COPPER_PLATE = ITEMS.register("copper_plate", () -> new Item(basic()));
    public static final RegistryObject<Item> COPPER_WIRE = ITEMS.register("copper_wire", () -> new Item(basic()));
    /** Sawmill blade (old {@code item.sawblade}); consumed when a sawmill has lost its blade. */
    public static final RegistryObject<Item> SAWBLADE = ITEMS.register("sawblade", () -> new Item(basic()));

    // --- bedrock ore ---
    /** Old {@code bedrock_ore_base}: raw sample carrying six Perlin density channels in NBT. */
    public static final RegistryObject<Item> BEDROCK_ORE_BASE = ITEMS.register("bedrock_ore_base",
        () -> new BedrockOreBaseItem(basic()));
    /** 26 grades x 6 types, flattened ids {@code bedrock_ore_<grade>_<type>} (BASE: {@code bedrock_ore_base_<type>}). */
    public static final Map<String, RegistryObject<Item>> BEDROCK_ORE_ITEMS = new LinkedHashMap<>();

    // --- block items (same registry id as the block, different registry) ---
    public static final RegistryObject<BlockItem> URANIUM_ORE = ITEMS.register("uranium_ore",
        () -> new BlockItem(ModBlocks.URANIUM_ORE.get(), basic()));
    public static final RegistryObject<BlockItem> THORIUM_ORE = ITEMS.register("thorium_ore",
        () -> new BlockItem(ModBlocks.THORIUM_ORE.get(), basic()));
    public static final RegistryObject<BlockItem> STONE_GNEISS = ITEMS.register("stone_gneiss",
        () -> new BlockItem(ModBlocks.STONE_GNEISS.get(), basic()));
    public static final RegistryObject<BlockItem> STONE_DEPTH = ITEMS.register("stone_depth",
        () -> new BlockItem(ModBlocks.STONE_DEPTH.get(), basic()));
    public static final RegistryObject<BlockItem> STONE_DEPTH_NETHER = ITEMS.register("stone_depth_nether",
        () -> new BlockItem(ModBlocks.STONE_DEPTH_NETHER.get(), basic()));
    public static final RegistryObject<BlockItem> BRICK_FIRE = ITEMS.register("brick_fire",
        () -> new BlockItem(ModBlocks.BRICK_FIRE.get(), basic()));
    /** Ecology registration batch 851: the old limestone block item (powder already existed). */
    public static final RegistryObject<BlockItem> LIMESTONE = ITEMS.register("limestone",
        () -> new BlockItem(ModBlocks.LIMESTONE.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_IRON = ITEMS.register("cluster_iron",
        () -> new BlockItem(ModBlocks.CLUSTER_IRON.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_TITANIUM =
        ITEMS.register("cluster_titanium",
            () -> new BlockItem(ModBlocks.CLUSTER_TITANIUM.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_ALUMINIUM =
        ITEMS.register("cluster_aluminium",
            () -> new BlockItem(ModBlocks.CLUSTER_ALUMINIUM.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_COPPER =
        ITEMS.register("cluster_copper",
            () -> new BlockItem(ModBlocks.CLUSTER_COPPER.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_DEPTH_IRON =
        ITEMS.register("cluster_depth_iron",
            () -> new BlockItem(ModBlocks.CLUSTER_DEPTH_IRON.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_DEPTH_TITANIUM =
        ITEMS.register("cluster_depth_titanium",
            () -> new BlockItem(ModBlocks.CLUSTER_DEPTH_TITANIUM.get(), basic()));
    public static final RegistryObject<BlockItem> CLUSTER_DEPTH_TUNGSTEN =
        ITEMS.register("cluster_depth_tungsten",
            () -> new BlockItem(ModBlocks.CLUSTER_DEPTH_TUNGSTEN.get(), basic()));
    public static final RegistryObject<BlockItem> GEYSIR_CHLORINE =
        ITEMS.register("geysir_chlorine",
            () -> new BlockItem(ModBlocks.GEYSIR_CHLORINE.get(), basic()));
    public static final RegistryObject<BlockItem> GEYSIR_NETHER =
        ITEMS.register("geysir_nether",
            () -> new BlockItem(ModBlocks.GEYSIR_NETHER.get(), basic()));

    // --- soyuz launch-pad structure blocks (2026-11-09 prep) --------------------------------
    public static final RegistryObject<BlockItem> CONCRETE = ITEMS.register("concrete",
        () -> new BlockItem(ModBlocks.CONCRETE.get(), basic()));
    public static final RegistryObject<BlockItem> CONCRETE_SMOOTH = ITEMS.register("concrete_smooth",
        () -> new BlockItem(ModBlocks.CONCRETE_SMOOTH.get(), basic()));
    public static final RegistryObject<BlockItem> STRUCT_LAUNCHER = ITEMS.register("struct_launcher",
        () -> new BlockItem(ModBlocks.STRUCT_LAUNCHER.get(), basic()));
    public static final RegistryObject<BlockItem> STRUCT_SCAFFOLD = ITEMS.register("struct_scaffold",
        () -> new BlockItem(ModBlocks.STRUCT_SCAFFOLD.get(), basic()));

    /** Generated material items (ingot/dust/plate/...); key is the full registry id. */
    public static final Map<String, RegistryObject<Item>> MATERIAL_ITEMS = new LinkedHashMap<>();
    /** Block items for generated material blocks. */
    public static final Map<String, RegistryObject<BlockItem>> MATERIAL_BLOCK_ITEMS = new LinkedHashMap<>();
    /** Block items for legacy decorative/elemental blocks (not in MaterialData). */
    public static final Map<String, RegistryObject<BlockItem>> LEGACY_BLOCK_ITEMS = new LinkedHashMap<>();
    /** Bucket items for ported legacy fluids (water/lava use vanilla buckets). */
    public static final Map<String, RegistryObject<Item>> FLUID_BUCKETS = new LinkedHashMap<>();
    /** Block items for ported legacy ore blocks. */
    public static final Map<String, RegistryObject<BlockItem>> ORE_ITEMS = new LinkedHashMap<>();
    /** Block items for deepslate ore variants. */
    public static final Map<String, RegistryObject<BlockItem>> DEEPSLATE_ORE_ITEMS = new LinkedHashMap<>();
    /** M1 legacy material items (ingot/nugget/billet/plate/wire/fragment/gem). */
    public static final Map<String, RegistryObject<Item>> LEGACY_MATERIAL_ITEMS = new LinkedHashMap<>();
    /** M2 legacy items (crystal/powder/chunk/scrap/dust). */
    public static final Map<String, RegistryObject<Item>> LEGACY_M2_ITEMS = new LinkedHashMap<>();
    /** Typed plastic scraps (CE flattened old ItemPlasticScrap metadata). */
    public static final String[] PLASTIC_SCRAP_IDS = { "board_blank", "board_converter", "board_transistor", "bridge_bios", "bridge_bus", "bridge_chipset", "bridge_cmos", "bridge_io", "bridge_north", "bridge_south", "card_board", "card_processor", "cpu_cache", "cpu_clock", "cpu_ext", "cpu_logic", "cpu_register", "cpu_socket", "mem_16k_a", "mem_16k_b", "mem_16k_c", "mem_16k_d", "mem_socket" };
    public static final Map<String, RegistryObject<Item>> PLASTIC_SCRAP_ITEMS = new LinkedHashMap<>();
    /** Collectible bobbleheads (CE {@code BlockBobble.BobbleType}, one flattened item each). */
    public static final Map<String, RegistryObject<Item>> BOBBLEHEAD_ITEMS = new LinkedHashMap<>();
    /** Old PowderRecipes items (dynamite/ballistite). */
    public static final RegistryObject<Item> BALL_DYNAMITE = ITEMS.register("ball_dynamite", () -> new LegacyItem(basic(), "ball_dynamite"));
    public static final RegistryObject<Item> BALLISTITE = ITEMS.register("ballistite", () -> new LegacyItem(basic(), "ballistite"));
    /** 1089: old {@code egg_glyphid}, the anvil-recyclable glyphid egg (CE spawner drop). */
    public static final RegistryObject<Item> EGG_GLYPHID = ITEMS.register("egg_glyphid",
        () -> new LegacyItem(basic(), "egg_glyphid"));
    /** Research-reactor depleted fuel plates (old {@code waste_plate_*}). */
    public static final Map<String, RegistryObject<Item>> WASTE_PLATES = new LinkedHashMap<>();
    /** Simple legacy foods (P0a). */
    public static final Map<String, RegistryObject<Item>> FOODS = new LinkedHashMap<>();
    /** Quirky legacy foods (P0h). */
    public static final Map<String, RegistryObject<Item>> SPECIAL_FOODS = new LinkedHashMap<>();
    /** Metal apples (P0i): three tiers per material plus euphemium. */
    public static final Map<String, RegistryObject<Item>> APPLES = registerApples();

    private static Map<String, RegistryObject<Item>> registerApples() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        registerApple(map, "apple_lead", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.LEAD_NUGGET);
        registerApple(map, "apple_lead_ingot", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.LEAD_INGOT);
        registerApple(map, "apple_lead_block", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.LEAD_BLOCK);
        registerApple(map, "apple_schrabidium", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.SA_NUGGET);
        registerApple(map, "apple_schrabidium_ingot", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.SA_INGOT);
        registerApple(map, "apple_schrabidium_block", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.SA_BLOCK);
        registerApple(map, "apple_euphemium", org.ffp.hbm1201resource.common.item
            .AppleItem.Kind.EUPHEMIUM);
        return map;
    }

    private static void registerApple(Map<String, RegistryObject<Item>> map, String id,
                                      org.ffp.hbm1201resource.common.item.AppleItem.Kind kind) {
        map.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .AppleItem(kind)));
    }
    /** Canned food (old {@code canned_conserve} metadata subtypes). */
    public static final Map<String, RegistryObject<Item>> CONSERVES = new LinkedHashMap<>();
    /** Medical consumables (P0c). */
    public static final Map<String, RegistryObject<Item>> MEDICAL = new LinkedHashMap<>();
    /** M5 machine parts: circuits, drivetrain, flat batteries/drills. */
    public static final Map<String, RegistryObject<Item>> LEGACY_M5_ITEMS = new LinkedHashMap<>();
    /** M5 machine upgrades. */
    public static final Map<String, RegistryObject<Item>> LEGACY_UPGRADE_ITEMS = new LinkedHashMap<>();
    /** M5 legacy batteries (long storage). */
    public static final Map<String, RegistryObject<Item>> LEGACY_BATTERY_ITEMS = new LinkedHashMap<>();
    /** M5 drillbits. */
    public static final Map<String, RegistryObject<Item>> LEGACY_DRILL_ITEMS = new LinkedHashMap<>();
    /** Press-family stamps (flat/plate/wire/circuit + calibers). */
    public static final Map<String, RegistryObject<Item>> LEGACY_STAMP_ITEMS = new LinkedHashMap<>();
    /** Arc-furnace fresh electrodes. */
    public static final Map<String, RegistryObject<Item>> ARC_ELECTRODES = new LinkedHashMap<>();
    /** Arc-furnace depleted electrodes. */
    public static final Map<String, RegistryObject<Item>> BURNT_ARC_ELECTRODES = new LinkedHashMap<>();
    /** Shredder blades (old {@code ItemBlades}); durability 0 = infinite. */
    public static final Map<String, RegistryObject<Item>> BLADES_ITEMS = new LinkedHashMap<>();
    /** Foundry casting molds (old {@code ItemMold} subtypes, one item id each). */
    public static final Map<String, RegistryObject<Item>> MOLD_ITEMS = new LinkedHashMap<>();

    /** Foundry scrap: material + amount in NBT, produced by shovel/bucket extraction. */
    public static final RegistryObject<Item> SCRAPS = ITEMS.register("scraps",
        () -> new ScrapItem(basic()));

    // Old durability values: steel 400, titanium 500, desh 0 (never wears).
    public static final RegistryObject<Item> BLADES_STEEL = ITEMS.register("blades_steel",
        () -> new LegacyBladesItem(new Item.Properties().durability(400), "blades_steel"));
    public static final RegistryObject<Item> BLADES_TITANIUM = ITEMS.register("blades_titanium",
        () -> new LegacyBladesItem(new Item.Properties().durability(500), "blades_titanium"));
    public static final RegistryObject<Item> BLADES_DESH = ITEMS.register("blades_desh",
        () -> new LegacyBladesItem(basic(), "blades_desh"));

    // --- M3 legacy portable fluid containers (capacity 1,000 mB, as in the old mod) ---
    public static final int CONTAINER_CAPACITY = 1_000;
    // Both ends of each family are handlers (see ResourceFluidContainerItem): the *_empty item
    // fills into the *_full one, so an empty container can be filled from a tank/bucket slot.
    // The self/forward references are qualified — a simple name inside its own initializer is a
    // compile error, and the suppliers only run during registry events.
    public static final RegistryObject<Item> CANISTER_EMPTY = ITEMS.register("canister_empty",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY,
            () -> ModItems.CANISTER_EMPTY.get(), () -> ModItems.CANISTER_FULL.get(),
            ResourceFluidContainerItem.Kind.CANISTER));
    public static final RegistryObject<Item> CANISTER_FULL = ITEMS.register("canister_full",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY, CANISTER_EMPTY,
            ResourceFluidContainerItem.Kind.CANISTER));
    public static final RegistryObject<Item> CANISTER_NAPALM = ITEMS.register("canister_napalm", () -> new LegacyItem(basic(), "canister_napalm"));
    public static final RegistryObject<Item> GAS_EMPTY = ITEMS.register("gas_empty",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY,
            () -> ModItems.GAS_EMPTY.get(), () -> ModItems.GAS_FULL.get(),
            ResourceFluidContainerItem.Kind.GAS_TANK));
    public static final RegistryObject<Item> GAS_FULL = ITEMS.register("gas_full",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY, GAS_EMPTY,
            ResourceFluidContainerItem.Kind.GAS_TANK));
    public static final RegistryObject<Item> FLUID_TANK_EMPTY = ITEMS.register("fluid_tank_empty",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY,
            () -> ModItems.FLUID_TANK_EMPTY.get(), () -> ModItems.FLUID_TANK_FULL.get(),
            ResourceFluidContainerItem.Kind.UNIVERSAL_TANK));
    public static final RegistryObject<Item> FLUID_TANK_FULL = ITEMS.register("fluid_tank_full",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY, FLUID_TANK_EMPTY,
            ResourceFluidContainerItem.Kind.UNIVERSAL_TANK));
    public static final RegistryObject<Item> FLUID_TANK_LEAD_EMPTY = ITEMS.register("fluid_tank_lead_empty",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY,
            () -> ModItems.FLUID_TANK_LEAD_EMPTY.get(), () -> ModItems.FLUID_TANK_LEAD_FULL.get(),
            ResourceFluidContainerItem.Kind.LEAD_TANK));
    public static final RegistryObject<Item> FLUID_TANK_LEAD_FULL = ITEMS.register("fluid_tank_lead_full",
        () -> new ResourceFluidContainerItem(basic(), CONTAINER_CAPACITY, FLUID_TANK_LEAD_EMPTY,
            ResourceFluidContainerItem.Kind.LEAD_TANK));

    // --- stage 1: legacy tools, duct tape and the fluid barrel family (CMD-551) ---
    /** Old {@code wrench}: steel sword, durability 500. */
    public static final RegistryObject<Item> WRENCH = ITEMS.register("wrench",
        () -> new WrenchItem(new Item.Properties(), 500, 2.0F));
    /** Old {@code wrench_archineer}: tougher (1000) and much harder hitting. */
    public static final RegistryObject<Item> WRENCH_ARCHINEER = ITEMS.register("wrench_archineer",
        () -> new WrenchItem(new Item.Properties(), 1000, 11.0F));
    /** Old {@code wrench_flipped}: easter-egg variant. */
    public static final RegistryObject<Item> WRENCH_FLIPPED = ITEMS.register("wrench_flipped",
        () -> new WrenchItem(new Item.Properties(), 250, 5.0F));
    public static final RegistryObject<Item> SCREWDRIVER = ITEMS.register("screwdriver",
        () -> new LegacyToolItem(new Item.Properties().durability(100),
            com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER, "screwdriver"));
    /** Old tooling durability 0 = never wears. */
    public static final RegistryObject<Item> SCREWDRIVER_DESH = ITEMS.register("screwdriver_desh",
        () -> new LegacyToolItem(basic(),
            com.fireflytech.core.api.machine.MachineToolType.SCREWDRIVER, "screwdriver_desh"));
    public static final RegistryObject<Item> HAND_DRILL = ITEMS.register("hand_drill",
        () -> new LegacyToolItem(new Item.Properties().durability(100),
            com.fireflytech.core.api.machine.MachineToolType.HAND_DRILL, "hand_drill"));
    public static final RegistryObject<Item> HAND_DRILL_DESH = ITEMS.register("hand_drill_desh",
        () -> new LegacyToolItem(basic(),
            com.fireflytech.core.api.machine.MachineToolType.HAND_DRILL, "hand_drill_desh"));
    public static final RegistryObject<Item> DUCTTAPE = ITEMS.register("ducttape",
        () -> new DuctTapeItem(basic()));

    /** Old {@code fluid_barrel} family: 16,000 mB, same fluid whitelist as the universal tank. */
    public static final int BARREL_CAPACITY = 16_000;
    public static final RegistryObject<Item> FLUID_BARREL_EMPTY = ITEMS.register("fluid_barrel_empty",
        () -> new ResourceFluidContainerItem(basic(), BARREL_CAPACITY,
            () -> ModItems.FLUID_BARREL_EMPTY.get(), () -> ModItems.FLUID_BARREL_FULL.get(),
            ResourceFluidContainerItem.Kind.UNIVERSAL_TANK));
    public static final RegistryObject<Item> FLUID_BARREL_FULL = ITEMS.register("fluid_barrel_full",
        () -> new ResourceFluidContainerItem(basic(), BARREL_CAPACITY, FLUID_BARREL_EMPTY,
            ResourceFluidContainerItem.Kind.UNIVERSAL_TANK));
    public static final RegistryObject<Item> FLUID_BARREL_INFINITE = ITEMS.register("fluid_barrel_infinite",
        () -> new InfiniteFluidBarrelItem(new Item.Properties()));

    public static final RegistryObject<Item> CELL_EMPTY = ITEMS.register("cell_empty", () -> new LegacyCellItem(basic(), "cell_empty", null));
    public static final RegistryObject<Item> CELL_UF6 = ITEMS.register("cell_uf6", () -> new LegacyCellItem(basic(), "cell_uf6", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_PUF6 = ITEMS.register("cell_puf6", () -> new LegacyCellItem(basic(), "cell_puf6", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_DEUTERIUM = ITEMS.register("cell_deuterium", () -> new LegacyCellItem(basic(), "cell_deuterium", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_TRITIUM = ITEMS.register("cell_tritium", () -> new LegacyCellItem(basic(), "cell_tritium", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_SAS3 = ITEMS.register("cell_sas3", () -> new LegacyCellItem(basic(), "cell_sas3", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_ANTIMATTER = ITEMS.register("cell_antimatter", () -> new LegacyCellItem(basic(), "cell_antimatter", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_ANTI_SCHRABIDIUM = ITEMS.register("cell_anti_schrabidium", () -> new LegacyCellItem(basic(), "cell_anti_schrabidium", CELL_EMPTY));
    public static final RegistryObject<Item> CELL_BALEFIRE = ITEMS.register("cell_balefire", () -> new LegacyCellItem(basic(), "cell_balefire", CELL_EMPTY));

    /** Old {@code can_key}: returned by every eaten conserve. */
    public static final RegistryObject<Item> CAN_KEY = ITEMS.register("can_key",
        () -> new LegacyItem(basic(), "can_key"));

    public static final RegistryObject<Item> SYRINGE_EMPTY = ITEMS.register("syringe_empty",
        () -> new LegacyItem(basic(), "syringe_empty"));
    public static final RegistryObject<Item> SYRINGE_METAL_EMPTY =
        ITEMS.register("syringe_metal_empty",
            () -> new LegacyItem(basic(), "syringe_metal_empty"));

    public static final RegistryObject<Item> PILL_HERBAL = ITEMS.register("pill_herbal",
        () -> new org.ffp.hbm1201resource.common.item.MedicalPillItem(
            org.ffp.hbm1201resource.common.item.MedicalPillItem.Kind.HERBAL));
    public static final RegistryObject<Item> PILL_RED = ITEMS.register("pill_red",
        () -> new org.ffp.hbm1201resource.common.item.MedicalPillItem(
            org.ffp.hbm1201resource.common.item.MedicalPillItem.Kind.RED));

    // --- bottle drinks and caps (old ItemEnergy.makeBottle family) ----------------------------
    public static final RegistryObject<Item> BOTTLE_EMPTY = ITEMS.register("bottle_empty",
        () -> new LegacyItem(basic(), "bottle_empty"));
    public static final RegistryObject<Item> BOTTLE2_EMPTY = ITEMS.register("bottle2_empty",
        () -> new LegacyItem(basic(), "bottle2_empty"));
    public static final RegistryObject<Item> BOTTLE_OPENER = ITEMS.register("bottle_opener",
        () -> new LegacyItem(basic(), "bottle_opener"));
    public static final RegistryObject<Item> CAP_NUKA = ITEMS.register("cap_nuka",
        () -> new LegacyItem(basic(), "cap_nuka"));
    public static final RegistryObject<Item> CAP_QUANTUM = ITEMS.register("cap_quantum",
        () -> new LegacyItem(basic(), "cap_quantum"));
    public static final RegistryObject<Item> CAP_SPARKLE = ITEMS.register("cap_sparkle",
        () -> new LegacyItem(basic(), "cap_sparkle"));
    public static final RegistryObject<Item> CAP_KORL = ITEMS.register("cap_korl",
        () -> new LegacyItem(basic(), "cap_korl"));
    public static final RegistryObject<Item> CAP_FRITZ = ITEMS.register("cap_fritz",
        () -> new LegacyItem(basic(), "cap_fritz"));

    public static final RegistryObject<Item> CAN_EMPTY = ITEMS.register("can_empty",
        () -> new LegacyItem(basic(), "can_empty"));
    public static final RegistryObject<Item> RING_PULL = ITEMS.register("ring_pull",
        () -> new LegacyItem(basic(), "ring_pull"));

    public static final Map<String, RegistryObject<Item>> CANNED_DRINKS = registerCannedDrinks();

    private static Map<String, RegistryObject<Item>> registerCannedDrinks() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        registerCannedDrink(map, "can_smart", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.SMART);
        registerCannedDrink(map, "can_creature", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.CREATURE);
        registerCannedDrink(map, "can_redbomb", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.REDBOMB);
        registerCannedDrink(map, "can_mrsugar", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.MRSUGAR);
        registerCannedDrink(map, "can_overcharge", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.OVERCHARGE);
        registerCannedDrink(map, "can_luna", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.LUNA);
        registerCannedDrink(map, "can_bepis", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.BEPIS);
        registerCannedDrink(map, "can_breen", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.BREEN);
        registerCannedDrink(map, "can_mug", org.ffp.hbm1201resource.common.item
            .CannedDrinkItem.Kind.MUG);
        return map;
    }

    private static void registerCannedDrink(Map<String, RegistryObject<Item>> map, String id,
                                            org.ffp.hbm1201resource.common.item
                                                .CannedDrinkItem.Kind kind) {
        map.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .CannedDrinkItem(kind)));
    }

    public static final Map<String, RegistryObject<Item>> SPECIAL_DRINKS = registerSpecialDrinks();

    private static Map<String, RegistryObject<Item>> registerSpecialDrinks() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        registerSpecialDrink(map, "coffee", org.ffp.hbm1201resource.common.item
            .SpecialDrinkItem.Kind.COFFEE);
        registerSpecialDrink(map, "coffee_radium", org.ffp.hbm1201resource.common.item
            .SpecialDrinkItem.Kind.COFFEE_RADIUM);
        registerSpecialDrink(map, "chocolate_milk", org.ffp.hbm1201resource.common.item
            .SpecialDrinkItem.Kind.CHOCOLATE_MILK);
        return map;
    }

    private static void registerSpecialDrink(Map<String, RegistryObject<Item>> map, String id,
                                             org.ffp.hbm1201resource.common.item
                                                 .SpecialDrinkItem.Kind kind) {
        map.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .SpecialDrinkItem(kind)));
    }

    public static final Map<String, RegistryObject<Item>> DRINKS = registerDrinks();

    private static Map<String, RegistryObject<Item>> registerDrinks() {
        Map<String, RegistryObject<Item>> map = new LinkedHashMap<>();
        registerDrink(map, "bottle_nuka", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.NUKA);
        registerDrink(map, "bottle_cherry", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.CHERRY);
        registerDrink(map, "bottle_quantum", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.QUANTUM);
        registerDrink(map, "bottle_sparkle", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.SPARKLE);
        registerDrink(map, "bottle_rad", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.RAD);
        registerDrink(map, "bottle2_korl", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.KORL);
        registerDrink(map, "bottle2_fritz", org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem.Kind.FRITZ);
        return map;
    }

    private static void registerDrink(Map<String, RegistryObject<Item>> map, String id,
                                      org.ffp.hbm1201resource.common.item.EnergyDrinkItem.Kind kind) {
        map.put(id, ITEMS.register(id, () -> new org.ffp.hbm1201resource.common.item
            .EnergyDrinkItem(kind)));
    }

    // --- M4 legacy ore drop items (flat items not covered by M1/M2) ---
    public static final RegistryObject<Item> FLUORITE = ITEMS.register("fluorite", () -> new LegacyItem(basic(), "fluorite"));
    public static final RegistryObject<Item> NITER = ITEMS.register("niter", () -> new LegacyItem(basic(), "niter"));
    public static final RegistryObject<Item> SULFUR = ITEMS.register("sulfur", () -> new LegacyItem(basic(), "sulfur"));
    public static final RegistryObject<Item> LIGNITE = ITEMS.register("lignite", () -> new LegacyItem(basic(), "lignite"));
    public static final RegistryObject<Item> CINNEBAR = ITEMS.register("cinnebar", () -> new LegacyItem(basic(), "cinnebar"));
    public static final RegistryObject<Item> OIL_TAR = ITEMS.register("oil_tar", () -> new LegacyItem(basic(), "oil_tar"));
    public static final RegistryObject<Item> COAL_INFERNAL = ITEMS.register("coal_infernal", () -> new LegacyItem(basic(), "coal_infernal"));

    static {
        for (MaterialInfo info : MaterialData.ALL) {
            for (MaterialShape shape : info.shapes()) {
                if (shape.isBlock()) continue;
                String id = shape.prefix() + "_" + info.id();
                MATERIAL_ITEMS.put(id, ITEMS.register(id,
                    () -> new MaterialItem(basic(), info, shape)));
            }
        }
        for (MaterialInfo info : MaterialData.ALL) {
            if (!info.has(MaterialShape.BLOCK)) continue;
            String id = "block_" + info.id();
            MATERIAL_BLOCK_ITEMS.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.MATERIAL_BLOCKS.get(id).get(), basic())));
        }
        for (var entry : ModBlocks.LEGACY_BLOCKS.entrySet()) {
            final String id = entry.getKey();
            LEGACY_BLOCK_ITEMS.put(id, ITEMS.register(id,
                () -> new BlockItem(ModBlocks.LEGACY_BLOCKS.get(id).get(), basic())));
        }
        for (FluidInfo info : FluidData.ALL) {
            if (info.id().equals("water") || info.id().equals("lava")) continue;
            String id = info.id() + "_bucket";
            FLUID_BUCKETS.put(id, ITEMS.register(id,
                () -> new BucketItem(() -> ModFluids.SOURCE.get(info.id()).get(),
                    new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET))));
        }
        for (OreData.OreInfo ore : OreData.ALL) {
            ORE_ITEMS.put(ore.id(), ITEMS.register(ore.id(),
                () -> new BlockItem(ModBlocks.ORES.get(ore.id()).get(), basic())));
        }
        for (org.ffp.hbm1201resource.common.ore.DeepslateOreData.Info info
                : org.ffp.hbm1201resource.common.ore.DeepslateOreData.ALL) {
            DEEPSLATE_ORE_ITEMS.put(info.id(), ITEMS.register(info.id(),
                () -> new BlockItem(ModBlocks.DEEPSLATE_ORES.get(info.id()).get(), basic())));
        }
        for (final org.ffp.hbm1201resource.common.ore.BedrockOreData.Grade grade
                : org.ffp.hbm1201resource.common.ore.BedrockOreData.GRADES) {
            for (final org.ffp.hbm1201resource.common.ore.BedrockOreData.Type type
                    : org.ffp.hbm1201resource.common.ore.BedrockOreData.ALL) {
                String id = org.ffp.hbm1201resource.common.ore.BedrockOreData.gradedItemId(grade, type);
                BEDROCK_ORE_ITEMS.put(id, ITEMS.register(id,
                    () -> new BedrockOreGradedItem(basic(), grade, type)));
            }
        }
        for (LegacyItemData.LegacyItemInfo info : LegacyItemData.ALL) {
            LEGACY_MATERIAL_ITEMS.put(info.id(), ITEMS.register(info.id(), () -> {
                if ("rag".equals(info.id())) {
                    return new org.ffp.hbm1201resource.common.item.RagItem(basic());
                }
                if ("survey_scanner".equals(info.id())) {
                    return new org.ffp.hbm1201resource.common.item.SurveyScannerItem(basic());
                }
                return new LegacyItem(basic(), info);
            }));
        }
        for (LegacyItemData.LegacyItemInfo info : LegacyM2ItemData.ALL) {
            LEGACY_M2_ITEMS.put(info.id(), ITEMS.register(info.id(), () -> {
                if ("ore_density_scanner".equals(info.id())) {
                    return new org.ffp.hbm1201resource.common.item.OreDensityScannerItem(basic());
                }
                return new LegacyItem(basic(), info);
            }));
        }
        for (String id : PLASTIC_SCRAP_IDS) {
            String name = "scrap_plastic_" + id;
            PLASTIC_SCRAP_ITEMS.put(name, ITEMS.register(name, () -> new LegacyItem(basic(), name)));
        }
        for (org.ffp.hbm1201resource.common.item.BobbleheadItem.Type type
                : org.ffp.hbm1201resource.common.item.BobbleheadItem.ALL) {
            BOBBLEHEAD_ITEMS.put("bobblehead_" + type.id(), ITEMS.register("bobblehead_" + type.id(),
                () -> new org.ffp.hbm1201resource.common.item.BobbleheadItem(basic(), type)));
        }
        for (String id : new String[] {"waste_plate_u233", "waste_plate_u235",
                "waste_plate_mox", "waste_plate_pu239", "waste_plate_sa326",
                "waste_plate_ra226be", "waste_plate_pu238be"}) {
            WASTE_PLATES.put(id, ITEMS.register(id, () -> new LegacyItem(basic(), id)));
        }
        registerFood("lemon", 3, 0.5F, false);
        registerFood("definitelyfood", 3, 0.5F, false);
        registerFood("fooditem", 2, 5.0F, false);
        registerFood("twinkie", 3, 0.25F, false);
        registerFood("static_sandwich", 6, 1.0F, false);
        registerFood("pudding", 6, 1.0F, false);
        registerFood("cheese", 5, 0.75F, false);
        registerFood("quesadilla", 8, 1.0F, false);
        FOODS.put("mucho_mango", ITEMS.register("mucho_mango",
            () -> new org.ffp.hbm1201resource.common.item.LegacyFoodItem("mucho_mango",
                10, 0.6F, true, java.util.List.of(
                    new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 200, 0)))));
        registerFood("loops", 4, 0.25F, false);
        registerFood("bio_wafer", 4, 2.0F, false);
        registerFood("balefire_scrambled", 6, 0.6F, false);
        registerFood("balefire_and_ham", 6, 0.6F, false);
        registerFood("spongebob_macaroni", 5, 1.0F, false);
        registerFood("glyphid_meat", 3, 0.5F, true);
        registerFood("glyphid_meat_grilled", 8, 0.75F, true);
        FOODS.put("glowing_stew", ITEMS.register("glowing_stew",
            () -> new net.minecraft.world.item.BowlFoodItem(new Item.Properties().food(
                new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(6).saturationMod(0.6F).build()))));

        registerSpecialFood("cotton_candy", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.COTTON_CANDY);
        registerSpecialFood("tem_flakes", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.TEM_FLAKES);
        registerSpecialFood("pancake", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.PANCAKE);
        registerSpecialFood("loop_stew", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.LOOP_STEW);
        registerSpecialFood("bomb_waffle", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.BOMB_WAFFLE);
        registerSpecialFood("schnitzel_vegan", org.ffp.hbm1201resource.common.item
            .SpecialFoodItem.Kind.SCHNITZEL_VEGAN);
        SPECIAL_FOODS.put("marshmallow", ITEMS.register("marshmallow",
            () -> new LegacyItem(basic(), "marshmallow")));
        SPECIAL_FOODS.put("marshmallow_roasted", ITEMS.register("marshmallow_roasted",
            () -> new LegacyItem(basic(), "marshmallow_roasted")));

        registerConserve("beef", 8, 0.75F);
        registerConserve("tuna", 4, 0.75F);
        registerConserve("mystery", 6, 0.5F);
        registerConserve("pashtet", 4, 0.5F);
        registerConserve("cheese", 3, 1.0F);
        registerConserve("slime", 15, 5.0F);
        registerConserve("milk", 5, 0.25F);
        registerConserve("ass", 6, 0.75F);
        registerConserve("pizza", 8, 0.75F);
        registerConserve("tube", 2, 0.25F);
        registerConserve("tomato", 4, 0.5F);
        registerConserve("asbestos", 7, 1.0F);
        registerConserve("bhole", 10, 1.0F);
        registerConserve("hotdogs", 5, 0.75F);
        registerConserve("leftovers", 1, 0.1F);
        registerConserve("yogurt", 3, 0.5F);
        registerConserve("stew", 5, 0.5F);
        registerConserve("chinese", 6, 0.1F);
        registerConserve("oil", 3, 1.0F);
        registerConserve("fist", 6, 0.75F);
        registerConserve("spam", 8, 1.0F);
        registerConserve("fried", 10, 0.75F);
        registerConserve("napalm", 6, 1.0F);
        registerConserve("diesel", 6, 1.0F);
        registerConserve("kerosene", 6, 1.0F);
        registerConserve("recursion", 1, 1.0F);
        registerConserve("bark", 2, 1.0F);

        registerMedical("syringe_metal_stimpak", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.STIMPAK);
        registerMedical("syringe_metal_medx", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.MEDX);
        registerMedical("syringe_metal_psycho", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.PSYCHO);
        registerMedical("syringe_metal_super", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.SUPER);
        registerMedical("syringe_taint", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.TAINT);
        registerMedical("med_bag", org.ffp.hbm1201resource.common.item
            .MedicalItem.Kind.MED_BAG);
        for (LegacyM5ItemData.Info info : LegacyM5ItemData.ALL) {
            LEGACY_M5_ITEMS.put(info.id(), ITEMS.register(info.id(), () -> {
                if ("back_tesla".equals(info.id())) {
                    return new org.ffp.hbm1201nuclear.common.item.mods.BackTeslaModItem();
                }
                return new LegacyItem(basic(), info.id());
            }));
        }
        for (LegacyUpgradeData.Info info : LegacyUpgradeData.ALL) {
            LEGACY_UPGRADE_ITEMS.put(info.id(), ITEMS.register(info.id(),
                () -> new LegacyUpgradeItem(new Item.Properties().stacksTo(info.stackSize()),
                    info.id(), info.type(), info.tier())));
        }
        for (LegacyBatteryData.Info info : LegacyBatteryData.ALL) {
            LEGACY_BATTERY_ITEMS.put(info.id(), ITEMS.register(info.id(),
                () -> new LegacyBatteryItem(basic(), info.id(), info.capacity(),
                    info.maxReceive(), info.maxExtract(), info.selfCharging(), info.creative())));
        }
        for (LegacyDrillData.Info info : LegacyDrillData.ALL) {
            LEGACY_DRILL_ITEMS.put(info.id(), ITEMS.register(info.id(),
                () -> new LegacyDrillbitItem(new Item.Properties().stacksTo(1), info.id(),
                    info.speed(), info.tier(), info.fortune(), info.vein(), info.silk())));
        }
        for (LegacyStampData.Info info : LegacyStampData.ALL) {
            LEGACY_STAMP_ITEMS.put(info.id(), ITEMS.register(info.id(),
                () -> new LegacyStampItem(new Item.Properties().stacksTo(1),
                    info.type(), info.durability())));
        }
        for (LegacyArcElectrodeData.Info info : LegacyArcElectrodeData.ALL) {
            ARC_ELECTRODES.put(info.id(), ITEMS.register(info.id(),
                () -> new LegacyArcElectrodeItem(basic(), info)));
            BURNT_ARC_ELECTRODES.put(info.burntId(), ITEMS.register(info.burntId(),
                () -> new LegacyBurntElectrodeItem(basic(), info)));
        }
        BLADES_ITEMS.put("blades_steel", BLADES_STEEL);
        BLADES_ITEMS.put("blades_titanium", BLADES_TITANIUM);
        BLADES_ITEMS.put("blades_desh", BLADES_DESH);

        registerMolds();
    }

    /** Old {@code ItemMold} registry: 9 small shape molds, 5 large molds and 2 multi molds. */
    private static void registerMolds() {
        registerMold("nugget", Mold.shape("nugget", false, MaterialShape.NUGGET, 1));
        registerMold("billet", Mold.shape("billet", false, MaterialShape.BILLET, 1));
        registerMold("ingot", Mold.shape("ingot", false, MaterialShape.INGOT, 1));
        registerMold("plate", Mold.shape("plate", false, MaterialShape.PLATE, 1));
        registerMold("wire", Mold.shape("wire", false, MaterialShape.WIRE, 8));
        registerMold("plate_cast", Mold.shape("plate_cast", false, MaterialShape.CASTPLATE, 1));
        registerMold("wire_dense", Mold.shape("wire_dense", false, MaterialShape.DENSEWIRE, 1));
        registerMold("shell", Mold.shape("shell", false, MaterialShape.SHELL, 1));
        registerMold("pipe", Mold.shape("pipe", false, MaterialShape.PIPE, 1));

        registerMold("ingots", Mold.shape("ingots", true, MaterialShape.INGOT, 9));
        registerMold("plates", Mold.shape("plates", true, MaterialShape.PLATE, 9));
        registerMold("plates_cast", Mold.shape("plates_cast", true, MaterialShape.CASTPLATE, 3));
        registerMold("wires_dense", Mold.shape("wires_dense", true, MaterialShape.DENSEWIRE, 9));
        registerMold("block", Mold.block());

        registerMold("blades", Mold.multi("blades", MaterialShape.INGOT.q(4), Map.of(
            "steel", () -> new ItemStack(BLADES_STEEL.get()),
            "titanium", () -> new ItemStack(BLADES_TITANIUM.get()))));
        registerMold("stamp", Mold.multi("stamp", MaterialShape.INGOT.q(4), Map.of(
            "stone", () -> stamp("stamp_stone_flat"),
            "iron", () -> stamp("stamp_iron_flat"),
            "steel", () -> stamp("stamp_steel_flat"),
            "titanium", () -> stamp("stamp_titanium_flat"),
            "obsidian", () -> stamp("stamp_obsidian_flat"))));
    }

    private static void registerMold(String name, Mold mold) {
        String id = "mold_" + name;
        MOLD_ITEMS.put(id, ITEMS.register(id,
            () -> new MoldItem(new Item.Properties().stacksTo(1), mold)));
    }

    private static ItemStack stamp(String id) {
        RegistryObject<Item> item = LEGACY_STAMP_ITEMS.get(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    private ModItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
