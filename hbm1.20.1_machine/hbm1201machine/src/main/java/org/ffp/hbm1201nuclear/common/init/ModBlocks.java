package org.ffp.hbm1201nuclear.common.init;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.Hbm1201nuclear;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.ffp.hbm1201nuclear.common.block.NuclearBombBlock;
import org.ffp.hbm1201nuclear.common.block.BalefireBlock;
import org.ffp.hbm1201nuclear.common.block.BurningEarthBlock;
import org.ffp.hbm1201nuclear.common.block.ApLandmineBlock;
import org.ffp.hbm1201nuclear.common.block.BarrelBlock;
import org.ffp.hbm1201nuclear.common.block.BombMultiBlock;
import org.ffp.hbm1201nuclear.common.block.ComponentNukeBlock;
import org.ffp.hbm1201nuclear.common.block.CrashedBombBlock;
import org.ffp.hbm1201nuclear.common.block.DeconBlock;
import org.ffp.hbm1201nuclear.common.block.FloodlightBlock;
import org.ffp.hbm1201nuclear.common.block.PistonInserterBlock;
import org.ffp.hbm1201nuclear.common.block.RefuelerBlock;
import org.ffp.hbm1201nuclear.common.block.CargoElevatorBlock;
import org.ffp.hbm1201nuclear.common.block.AnvilBlock;
import org.ffp.hbm1201nuclear.common.block.VendingMachineBlock;
import org.ffp.hbm1201nuclear.common.block.FireworksBlock;
import org.ffp.hbm1201nuclear.common.block.FlameWarBlock;
import org.ffp.hbm1201nuclear.common.block.MiningChargeBlock;
import org.ffp.hbm1201nuclear.common.block.NukePrototypeBlock;
import org.ffp.hbm1201nuclear.common.block.RadonGasBlock;
import org.ffp.hbm1201nuclear.common.block.ResidueBlock;
import org.ffp.hbm1201nuclear.common.block.TaintBlock;
import org.ffp.hbm1201nuclear.common.block.ThermoBombBlock;
import org.ffp.hbm1201nuclear.common.block.ToxicBlock;
import org.ffp.hbm1201nuclear.common.block.VolcanoCoreBlock;
import org.ffp.hbm1201nuclear.common.block.FalloutBlock;
import org.ffp.hbm1201nuclear.common.block.FrozenGrassBlock;
import org.ffp.hbm1201nuclear.common.block.ImpactDirtBlock;
import org.ffp.hbm1201nuclear.common.block.LeavesLayerBlock;
import org.ffp.hbm1201nuclear.common.block.ExplosiveChargeBlock;
import org.ffp.hbm1201nuclear.common.block.LandmineBlock;
import org.ffp.hbm1201nuclear.common.block.NukeBoyBlock;
import org.ffp.hbm1201nuclear.common.block.NukeCustomBlock;
import org.ffp.hbm1201nuclear.common.block.NukeFstbmbBlock;
import org.ffp.hbm1201nuclear.common.block.NukeN2Block;
import org.ffp.hbm1201nuclear.common.block.NukeTsarBlock;
import org.ffp.hbm1201nuclear.common.block.RadioactiveStepBlock;
import org.ffp.hbm1201nuclear.common.block.SellafieldBlock;
import org.ffp.hbm1201nuclear.common.block.EcologyPlantBlock;
import org.ffp.hbm1201nuclear.common.block.ExplosionCakeBlock;
import org.ffp.hbm1201nuclear.common.block.GiantCarvedPumpkinBlock;
import org.ffp.hbm1201nuclear.common.block.IrradiatedBambooBlock;
import org.ffp.hbm1201nuclear.common.block.IrradiatedKelpBlock;
import org.ffp.hbm1201nuclear.common.block.IrradiatedKelpPlantBlock;
import org.ffp.hbm1201nuclear.common.block.IrradiatedSculkVeinBlock;
import org.ffp.hbm1201nuclear.common.block.SaFlameBlock;
import org.ffp.hbm1201nuclear.common.block.WasteEarthBlock;
import org.ffp.hbm1201nuclear.common.block.WasteLeavesBlock;
import org.ffp.hbm1201nuclear.common.block.WasteReedBlock;
import org.ffp.hbm1201nuclear.common.block.WasteTallPlantBlock;
import org.ffp.hbm1201nuclear.common.block.WasteVariantPlantBlock;
import org.ffp.hbm1201nuclear.common.bomb.LandmineSpec;

/** Block registry for the nuclear module. */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, Hbm1201nuclear.MODID);

    /** Detonates in place on right-click (see {@link NuclearBombBlock}). */
    public static final RegistryObject<Block> NUCLEAR_BOMB = BLOCKS.register("nuclear_bomb", NuclearBombBlock::new);
    /** Old Little Boy: five components + redstone (see {@link NukeBoyBlock}). */
    public static final RegistryObject<Block> NUKE_BOY = BLOCKS.register("nuke_boy", NukeBoyBlock::new);
    /** Old The Gadget: wiring + 4 early lenses + core (see {@link ComponentNukeBlock}). */
    public static final RegistryObject<Block> NUKE_GADGET = BLOCKS.register("nuke_gadget",
        () -> new ComponentNukeBlock(ComponentNukeSpecs.GADGET,
            () -> ModBlockEntities.NUKE_GADGET.get()));
    /** Old Fat Man: igniter + 4 early lenses + core (see {@link ComponentNukeBlock}). */
    public static final RegistryObject<Block> NUKE_MAN = BLOCKS.register("nuke_man",
        () -> new ComponentNukeBlock(ComponentNukeSpecs.MAN,
            () -> ModBlockEntities.NUKE_MAN.get()));
    /** Old Ivy Mike: 4 lenses + core, optional deuterium stage (see {@link ComponentNukeBlock}). */
    public static final RegistryObject<Block> NUKE_MIKE = BLOCKS.register("nuke_mike",
        () -> new ComponentNukeBlock(ComponentNukeSpecs.MIKE,
            () -> ModBlockEntities.NUKE_MIKE.get()));
    /** Old F.L.E.I.J.A.: 2 igniters + 3 propellant + 6 U-235 charges (see {@link ComponentNukeBlock}). */
    public static final RegistryObject<Block> NUKE_FLEIJA = BLOCKS.register("nuke_fleija",
        () -> new ComponentNukeBlock(ComponentNukeSpecs.FLEIJA,
            () -> ModBlockEntities.NUKE_FLEIJA.get()));
    /** Old The Blue Rinse: 4 igniters + 4 charges + solinium core (see {@link ComponentNukeBlock}). */
    public static final RegistryObject<Block> NUKE_SOLINIUM = BLOCKS.register("nuke_solinium",
        () -> new ComponentNukeBlock(ComponentNukeSpecs.SOLINIUM,
            () -> ModBlockEntities.NUKE_SOLINIUM.get()));
    /** Old Tsar Bomba: four lenses + plutonium core, optional Tsar core (see {@link NukeTsarBlock}). */
    public static final RegistryObject<Block> NUKE_TSAR =
        BLOCKS.register("nuke_tsar", NukeTsarBlock::new);
    /** Old N² Mine: twelve large explosive charges (see {@link NukeN2Block}). */
    public static final RegistryObject<Block> NUKE_N2 =
        BLOCKS.register("nuke_n2", NukeN2Block::new);
    /** Old Balefire bomb: one balefire egg + one battery (see {@link NukeFstbmbBlock}). */
    public static final RegistryObject<Block> NUKE_FSTBMB =
        BLOCKS.register("nuke_fstbmb", NukeFstbmbBlock::new);
    /** Old custom nuke: 27 data-driven rod slots (see {@link NukeCustomBlock}). */
    public static final RegistryObject<Block> NUKE_CUSTOM =
        BLOCKS.register("nuke_custom", NukeCustomBlock::new);
    /** Old multi purpose bomb: four TNT charges + two modifier slots (see {@link BombMultiBlock}). */
    public static final RegistryObject<Block> BOMB_MULTI =
        BLOCKS.register("bomb_multi", BombMultiBlock::new);
    /** Old prototype warhead: fourteen components + the igniter. */
    public static final RegistryObject<Block> NUKE_PROTOTYPE =
        BLOCKS.register("nuke_prototype", NukePrototypeBlock::new);

    // --- crashed warheads (old BlockCrashedBomb metadata variants) --------------
    public static final RegistryObject<Block> CRASHED_BALEFIRE =
        BLOCKS.register("crashed_balefire",
            () -> new CrashedBombBlock(CrashedBombBlock.DudType.BALEFIRE));
    public static final RegistryObject<Block> CRASHED_BOMB_CONVENTIONAL =
        BLOCKS.register("crashed_bomb_conventional",
            () -> new CrashedBombBlock(CrashedBombBlock.DudType.CONVENTIONAL));
    public static final RegistryObject<Block> CRASHED_BOMB_NUKE =
        BLOCKS.register("crashed_bomb_nuke",
            () -> new CrashedBombBlock(CrashedBombBlock.DudType.NUKE));
    public static final RegistryObject<Block> CRASHED_BOMB_SALTED =
        BLOCKS.register("crashed_bomb_salted",
            () -> new CrashedBombBlock(CrashedBombBlock.DudType.SALTED));

    // --- landmines (P3): primes itself, triggers on living entities, defused with the defuser ---
    public static final RegistryObject<Block> MINE_AP =
        BLOCKS.register("mine_ap", () -> new ApLandmineBlock(LandmineSpec.AP));
    public static final RegistryObject<Block> MINE_HE =
        BLOCKS.register("mine_he", () -> new LandmineBlock(LandmineSpec.HE));
    public static final RegistryObject<Block> MINE_SHRAP =
        BLOCKS.register("mine_shrap", () -> new LandmineBlock(LandmineSpec.SHRAP));
    public static final RegistryObject<Block> MINE_FAT =
        BLOCKS.register("mine_fat", () -> new LandmineBlock(LandmineSpec.FAT));
    public static final RegistryObject<Block> MINE_NAVAL =
        BLOCKS.register("mine_naval", () -> new LandmineBlock(LandmineSpec.NAVAL));

    /** Old {@code decon}: player decontaminator; clears dose of entities in its footprint. */
    public static final RegistryObject<Block> DECON =
        BLOCKS.register("decon", DeconBlock::new);

    /** Old {@code vending_machine}: token-operated soda/snack dispenser. */
    public static final RegistryObject<Block> VENDING_MACHINE =
        BLOCKS.register("vending_machine", VendingMachineBlock::new);

    /** Old {@code floodlight}: powered directional beam light. */
    public static final RegistryObject<Block> FLOODLIGHT =
        BLOCKS.register("floodlight", FloodlightBlock::new);

    /** Old {@code piston_inserter}: redstone-pulsed one-item inserter. */
    public static final RegistryObject<Block> PISTON_INSERTER =
        BLOCKS.register("piston_inserter", PistonInserterBlock::new);

    /** Old {@code refueler}: jetpack filling pedestal. */
    public static final RegistryObject<Block> REFUELER =
        BLOCKS.register("refueler", RefuelerBlock::new);

    /** Old {@code cargo_elevator}: toggleable lift platform. */
    public static final RegistryObject<Block> CARGO_ELEVATOR =
        BLOCKS.register("cargo_elevator", CargoElevatorBlock::new);

    /** Old {@code anvil_*}: 12 material-tiered smithing stations. */
    public static final Map<String, RegistryObject<Block>> ANVILS = registerAnvils();

    private static Map<String, RegistryObject<Block>> registerAnvils() {
        Map<String, RegistryObject<Block>> map = new LinkedHashMap<>();
        anvil(map, "iron", 1);
        anvil(map, "lead", 1);
        anvil(map, "steel", 2);
        anvil(map, "desh", 3);
        anvil(map, "ferrouranium", 4);
        anvil(map, "saturnite", 5);
        anvil(map, "bismuth_bronze", 5);
        anvil(map, "arsenic_bronze", 5);
        anvil(map, "schrabidate", 6);
        anvil(map, "dnt", 7);
        anvil(map, "osmiridium", 8);
        anvil(map, "murky", 1916169);
        return map;
    }

    private static void anvil(Map<String, RegistryObject<Block>> map, String id, int tier) {
        map.put(id, BLOCKS.register("anvil_" + id, () -> new AnvilBlock(tier, id)));
    }

    /** Old {@code det_cord}: cheap chain fuse, 1.5-power vanilla blast. */
    public static final RegistryObject<Block> DET_CORD =
        BLOCKS.register("det_cord",
            () -> new ExplosiveChargeBlock(ExplosiveChargeBlock.Kind.CORD));
    /** Old {@code det_charge}: radius-15 crater blast. */
    public static final RegistryObject<Block> DET_CHARGE =
        BLOCKS.register("det_charge",
            () -> new ExplosiveChargeBlock(ExplosiveChargeBlock.Kind.CHARGE));
    /** Old {@code det_nuke}: missile warhead charge (BombConfig.missileRadius). */
    public static final RegistryObject<Block> DET_NUKE =
        BLOCKS.register("det_nuke",
            () -> new ExplosiveChargeBlock(ExplosiveChargeBlock.Kind.NUKE));
    /** Old {@code det_miner}: the mining charge (all drops, no entity damage). */
    public static final RegistryObject<Block> DET_MINER =
        BLOCKS.register("det_miner", MiningChargeBlock::new);

    // --- P5 special warheads ---------------------------------------------------
    /** Old {@code therm_exo}: scorches the terrain and fires everything nearby. */
    public static final RegistryObject<Block> THERM_EXO =
        BLOCKS.register("therm_exo", () -> new ThermoBombBlock(true));
    /** Old {@code therm_endo}: freezes the terrain and encases entities in ice. */
    public static final RegistryObject<Block> THERM_ENDO =
        BLOCKS.register("therm_endo", () -> new ThermoBombBlock(false));
    /** Old {@code flame_war}: the 150-blast saturation barrage. */
    public static final RegistryObject<Block> FLAME_WAR =
        BLOCKS.register("flame_war", FlameWarBlock::new);
    /** Old {@code fireworks}: launches a message into the sky on redstone. */
    public static final RegistryObject<Block> FIREWORKS =
        BLOCKS.register("fireworks", FireworksBlock::new);

    // --- old nuke-tab barrels (RedBarrel / YellowBarrel) -----------------------
    public static final RegistryObject<Block> BARREL_RED =
        BLOCKS.register("red_barrel", () -> new BarrelBlock(BarrelBlock.Style.RED));
    public static final RegistryObject<Block> BARREL_PINK =
        BLOCKS.register("pink_barrel", () -> new BarrelBlock(BarrelBlock.Style.PINK));
    public static final RegistryObject<Block> BARREL_YELLOW =
        BLOCKS.register("yellow_barrel", () -> new BarrelBlock(BarrelBlock.Style.YELLOW));
    public static final RegistryObject<Block> BARREL_VITRIFIED =
        BLOCKS.register("vitrified_barrel",
            () -> new BarrelBlock(BarrelBlock.Style.VITRIFIED));
    public static final RegistryObject<Block> BARREL_LOX =
        BLOCKS.register("lox_barrel", () -> new BarrelBlock(BarrelBlock.Style.LOX));
    public static final RegistryObject<Block> BARREL_TAINT =
        BLOCKS.register("taint_barrel", () -> new BarrelBlock(BarrelBlock.Style.TAINT));
    /** Old {@code taint}: the spreading taint left by the residue barrel (hidden in the old tab). */
    public static final RegistryObject<Block> TAINT =
        BLOCKS.register("taint", TaintBlock::new);
    /** Old {@code toxic_block}: the toxic fluid surface (solid approximation for now). */
    public static final RegistryObject<Block> TOXIC_BLOCK =
        BLOCKS.register("toxic_block", ToxicBlock::new);
    /** Old {@code gas_radon_dense}: dense radon gas. */
    public static final RegistryObject<Block> GAS_RADON_DENSE =
        BLOCKS.register("gas_radon_dense", RadonGasBlock::new);
    /** Community edition {@code residue}: fading cloud residue. */
    public static final RegistryObject<Block> RESIDUE =
        BLOCKS.register("residue", ResidueBlock::new);

    // --- volcano cores (old BlockVolcano metadata variants) ---------------------
    public static final RegistryObject<Block> VOLCANO_CORE =
        BLOCKS.register("volcano_core",
            () -> new VolcanoCoreBlock(VolcanoCoreBlock.Variant.STATIC_ACTIVE));
    public static final RegistryObject<Block> VOLCANO_CORE_EXTINGUISHING =
        BLOCKS.register("volcano_core_extinguishing",
            () -> new VolcanoCoreBlock(VolcanoCoreBlock.Variant.STATIC_EXTINGUISHING));
    public static final RegistryObject<Block> VOLCANO_CORE_GROWING =
        BLOCKS.register("volcano_core_growing",
            () -> new VolcanoCoreBlock(VolcanoCoreBlock.Variant.GROWING_ACTIVE));
    public static final RegistryObject<Block> VOLCANO_CORE_GROWING_EXTINGUISHING =
        BLOCKS.register("volcano_core_growing_extinguishing",
            () -> new VolcanoCoreBlock(VolcanoCoreBlock.Variant.GROWING_EXTINGUISHING));
    public static final RegistryObject<Block> VOLCANO_CORE_SMOLDERING =
        BLOCKS.register("volcano_core_smoldering",
            () -> new VolcanoCoreBlock(VolcanoCoreBlock.Variant.SMOLDERING));

    // --- Balefire terrain (old ExplosionBalefire output) ---
    /** Old {@code balefire}: the green flame at the bottom of a shaft. */
    public static final RegistryObject<Block> BALEFIRE =
        BLOCKS.register("balefire", BalefireBlock::new);
    /**
     * The community edition sellafite family: molten radioactive deposits with rising radiation
     * (2.5 / 5 / 10 / 20 / 40 / 80 / 2000) and fire on the hottest three. Old
     * {@code BlockSellafield} cooling and per-level recolouring were replaced by separate blocks
     * in the community edition; this port follows that.
     */
    public static final RegistryObject<Block> SELLAFIELD_SLAKED =
        sellafield("sellafield_slaked", 2.5F, 0, 0, 5.0F, 6.0F);
    public static final RegistryObject<Block> SELLAFIELD_0 =
        sellafield("sellafield_0", 5.0F, 0, 0, 5.0F, 6.0F);
    public static final RegistryObject<Block> SELLAFIELD_1 =
        sellafield("sellafield_1", 10.0F, 1, 0, 5.0F, 6.0F);
    public static final RegistryObject<Block> SELLAFIELD_2 =
        sellafield("sellafield_2", 20.0F, 2, 0, 5.0F, 6.0F);
    public static final RegistryObject<Block> SELLAFIELD_3 =
        sellafield("sellafield_3", 40.0F, 3, 2, 5.0F, 7.0F);
    public static final RegistryObject<Block> SELLAFIELD_4 =
        sellafield("sellafield_4", 80.0F, 4, 10, 5.0F, 8.0F);
    /** Old {@code sellafield_core}: the corium at the centre of a sellafite crater. */
    public static final RegistryObject<Block> SELLAFIELD_CORE =
        sellafield("sellafield_core", 2000.0F, 10, 15, 10.0F, 9.0F);

    // --- P1 transition blocks (2026-11-17) ------------------------------------
    /**
     * Outer ring of a crater in deepslate terrain: scorched but not yet molten. Kept as a plain
     * block; the fallout rules promote it to {@link #WASTE_DEEPSLATE} nearer the centre.
     */
    public static final RegistryObject<Block> SCORCHED_DEEPSLATE =
        BLOCKS.register("scorched_deepslate", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE).strength(3.0F, 6.0F).lightLevel(state -> 9)
            .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    /** Mid-ring radioactive deepslate. Walking radiation only: no per-block scheduled pulses. */
    public static final RegistryObject<Block> WASTE_DEEPSLATE =
        BLOCKS.register("waste_deepslate", () -> new RadioactiveStepBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.0F, 6.0F)
                .lightLevel(state -> 4)
                .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops(), 5 * 20, 0));
    /** Mid-ring radioactive tuff; also used for calcite and dripstone. */
    public static final RegistryObject<Block> WASTE_TUFF =
        BLOCKS.register("waste_tuff", () -> new RadioactiveStepBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY)
                .strength(3.0F, 6.0F).sound(SoundType.TUFF).requiresCorrectToolForDrops(),
            5 * 20, 0));
    /** Sand melted into a glassy, weakly radioactive sheet. */
    public static final RegistryObject<Block> TRINITITE_GLASS =
        BLOCKS.register("trinitite_glass", () -> new RadioactiveStepBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.3F)
                .sound(SoundType.GLASS).noOcclusion()
                .isViewBlocking((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false), 5 * 20, 2));

    // --- old sellafield ore family + bedrock (2026-11-17) ---------------------
    public static final RegistryObject<Block> ORE_SELLAFIELD_DIAMOND =
        sellafieldOre("ore_sellafield_diamond", 10.0F, 1, 0);
    public static final RegistryObject<Block> ORE_SELLAFIELD_EMERALD =
        sellafieldOre("ore_sellafield_emerald", 10.0F, 1, 0);
    public static final RegistryObject<Block> ORE_SELLAFIELD_URANIUM =
        sellafieldOre("ore_sellafield_uranium", 20.0F, 2, 0);
    public static final RegistryObject<Block> ORE_SELLAFIELD_URANIUM_SCORCHED =
        sellafieldOre("ore_sellafield_uranium_scorched", 20.0F, 2, 0);
    public static final RegistryObject<Block> ORE_SELLAFIELD_SCHRABIDIUM =
        sellafieldOre("ore_sellafield_schrabidium", 40.0F, 3, 0);
    public static final RegistryObject<Block> ORE_SELLAFIELD_RADGEM =
        sellafieldOre("ore_sellafield_radgem", 40.0F, 3, 0);
    /** Old {@code sellafield_bedrock}: unbreakable, no drops, no radiation of its own. */
    public static final RegistryObject<Block> SELLAFIELD_BEDROCK =
        BLOCKS.register("sellafield_bedrock", () -> new SellafieldBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE)
                .strength(-1.0F, 3_600_000.0F).noLootTable().sound(SoundType.STONE),
            0.0F, 0, 0));

    // --- old corium family (2026-11-17) ---------------------------------------
    public static final RegistryObject<Block> BLOCK_CORIUM =
        BLOCKS.register("block_corium", () -> new SellafieldBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(100.0F, 6000.0F)
                .lightLevel(state -> 10)
                .sound(SoundType.STONE).requiresCorrectToolForDrops(),
            100.0F, 8, 10));
    public static final RegistryObject<Block> BLOCK_CORIUM_COBBLE =
        BLOCKS.register("block_corium_cobble", () -> new SellafieldBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(100.0F, 6000.0F)
                .sound(SoundType.STONE).requiresCorrectToolForDrops(), 20.0F, 3, 0));

    private static RegistryObject<Block> sellafieldOre(String name, float radiation,
                                                       int walkingLevel, int fireSeconds) {
        return BLOCKS.register(name, () -> new SellafieldBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIRT).strength(5.0F, 6.0F).sound(SoundType.STONE)
            .requiresCorrectToolForDrops(), radiation, walkingLevel, fireSeconds));
    }

    /** Canonical mineral materials that get a molten sellafield ore variant. */
    public static final List<String> SELLAFIELD_ORE_MATERIALS = List.of(
        "diamond", "emerald", "radgem", "schrabidium", "uranium",
        "thorium", "titanium", "sulfur", "niter", "copper", "tungsten", "aluminium",
        "fluorite", "lead", "beryllium", "lignite", "asbestos", "coal", "plutonium",
        "phosphorus", "cobalt", "iron", "gold", "lithium", "rare", "cinnebar",
        "zirconium", "borax", "alexandrite", "australium", "coltan", "tikite",
        "osmiridium", "neodymium");

    /** Material -> molten ore block, including the five legacy special variants. */
    public static final Map<String, RegistryObject<Block>> SELLAFIELD_ORES =
        new LinkedHashMap<>();

    static {
        SELLAFIELD_ORES.put("diamond", ORE_SELLAFIELD_DIAMOND);
        SELLAFIELD_ORES.put("emerald", ORE_SELLAFIELD_EMERALD);
        SELLAFIELD_ORES.put("radgem", ORE_SELLAFIELD_RADGEM);
        SELLAFIELD_ORES.put("schrabidium", ORE_SELLAFIELD_SCHRABIDIUM);
        SELLAFIELD_ORES.put("uranium", ORE_SELLAFIELD_URANIUM);
        for (String material : SELLAFIELD_ORE_MATERIALS) {
            if (SELLAFIELD_ORES.containsKey(material)) continue;
            SELLAFIELD_ORES.put(material,
                sellafieldOre("ore_sellafield_" + material, 10.0F, 1, 0));
        }
    }

    private static RegistryObject<Block> sellafield(String name, float radiation, int walkingLevel,
                                                    int fireSeconds, float hardness,
                                                    float resistance) {
        return BLOCKS.register(name, () -> new SellafieldBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIRT).strength(hardness, resistance).sound(SoundType.STONE),
            radiation, walkingLevel, fireSeconds));
    }
    /** Old {@code block_schrabidium_cluster}: the balefire stops at these and transmutes them. */
    public static final RegistryObject<Block> SCHRABIDIUM_CLUSTER =
        BLOCKS.register("block_schrabidium_cluster", () -> new RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .strength(5.0F, 60000.0F).sound(SoundType.STONE)));
    /** Old {@code block_euphemium_cluster}: what a schrabidium cluster becomes. */
    public static final RegistryObject<Block> EUPHEMIUM_CLUSTER =
        BLOCKS.register("block_euphemium_cluster", () -> new RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK)
                .strength(5.0F, 60000.0F).sound(SoundType.STONE)));

    // --- fallout wasteland (old WasteEarth / WasteLeaves / trinitite / waste wood) ---
    public static final RegistryObject<Block> WASTE_EARTH = BLOCKS.register("waste_earth",
        () -> new WasteEarthBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
            .strength(0.6F).sound(SoundType.GRASS), false));
    public static final RegistryObject<Block> WASTE_MYCELIUM = BLOCKS.register("waste_mycelium",
        () -> new WasteEarthBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
            .strength(0.6F).sound(SoundType.GRASS), true));
    public static final RegistryObject<Block> WASTE_LEAVES = BLOCKS.register("waste_leaves",
        () -> new WasteLeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
            .strength(0.2F).sound(SoundType.GRASS).noOcclusion().randomTicks()
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)));
    // Old BlockOre walking hazard: level II radiation potion for 5 s.
    public static final RegistryObject<Block> WASTE_TRINITITE = BLOCKS.register("waste_trinitite",
        () -> new RadioactiveStepBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
            .strength(5.0F, 10.0F).sound(SoundType.STONE), 5 * 20, 2));
    public static final RegistryObject<Block> WASTE_TRINITITE_RED =
        BLOCKS.register("waste_trinitite_red",
            () -> new RadioactiveStepBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(5.0F, 10.0F).sound(SoundType.STONE), 5 * 20, 2));
    public static final RegistryObject<Block> WASTE_LOG = BLOCKS.register("waste_log",
        () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(2.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> WASTE_PLANKS = BLOCKS.register("waste_planks",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(2.0F).sound(SoundType.WOOD)));

    // --- nuclear winter / impact wasteland (old burning_earth / frozen_* / impact_dirt) ---
    /** Old {@code burning_earth}: spreads fire and turns into impact dirt (see BurningEarthBlock). */
    public static final RegistryObject<Block> BURNING_EARTH = BLOCKS.register("burning_earth",
        () -> new BurningEarthBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
            .strength(0.6F).sound(SoundType.GRASS)));
    /** Old {@code frozen_grass}: slowness III on step, drops a snowball. */
    public static final RegistryObject<Block> FROZEN_GRASS = BLOCKS.register("frozen_grass",
        () -> new FrozenGrassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
            .strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    /** Old {@code frozen_dirt}: plain frozen ground, drops a snowball. */
    public static final RegistryObject<Block> FROZEN_DIRT = BLOCKS.register("frozen_dirt",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
            .strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    /** Old {@code frozen_log}: frozen pillar, drops 2-4 snowballs. */
    public static final RegistryObject<Block> FROZEN_LOG = BLOCKS.register("frozen_log",
        () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    /** Old {@code frozen_planks}: frozen planks, drops a snowball. */
    public static final RegistryObject<Block> FROZEN_PLANKS = BLOCKS.register("frozen_planks",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(0.5F, 2.5F).sound(SoundType.GLASS)));
    /** Old {@code impact_dirt}: regrows into grass, reverts near grass (see ImpactDirtBlock). */
    public static final RegistryObject<Block> IMPACT_DIRT = BLOCKS.register("impact_dirt",
        () -> new ImpactDirtBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
            .strength(0.5F).sound(SoundType.GRAVEL)));
    /** Old {@code leaves_layer}: 1/8-block dead-leaf mat, replaceable, no drops. */
    public static final RegistryObject<Block> LEAVES_LAYER = BLOCKS.register("leaves_layer",
        () -> new LeavesLayerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
            .strength(0.1F).sound(SoundType.GRASS).noOcclusion().replaceable()
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)));

    /** Old {@code block_fallout}: thin ash layer left by {@code EntityFalloutRain}. */
    public static final RegistryObject<Block> BLOCK_FALLOUT =
        BLOCKS.register("block_fallout", () -> new FalloutBlock(FalloutBlock.properties()));

    /** Old {@code armor_table}: opens the armor modification screen (no tile entity). */
    public static final RegistryObject<Block> ARMOR_TABLE =
        BLOCKS.register("armor_table", org.ffp.hbm1201nuclear.common.block.ArmorTableBlock::new);

    // --- ecology registration batch 851 -------------------------------------------------
    // Placeholder block classes/properties only. Growth, conversion, fallout rules, sculk
    // spreading and world generation arrive in the ecology line batches (852+).
    private static BlockBehaviour.Properties plantProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
            .noCollission().instabreak().sound(SoundType.GRASS).noOcclusion()
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties ecologyStone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(hardness, resistance).sound(SoundType.STONE);
    }

    /** Old {@code dirt_dead}: dead ground left by pollution; falling block. */
    public static final RegistryObject<Block> DIRT_DEAD = BLOCKS.register("dirt_dead",
        () -> new FallingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
            .strength(0.5F).sound(SoundType.GRAVEL)));
    /** Old {@code dirt_oily}: oil-soaked ground; falling block. */
    public static final RegistryObject<Block> DIRT_OILY = BLOCKS.register("dirt_oily",
        () -> new FallingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
            .strength(0.5F).sound(SoundType.GRAVEL)));
    /** Old {@code plant_dead}: dead plant variants (metadata becomes block states later). */
    public static final RegistryObject<Block> PLANT_DEAD = BLOCKS.register("plant_dead",
        () -> new WasteVariantPlantBlock(plantProperties()));
    /** Old {@code plant_flower}: tobacco/foxglove/nightshade/weed plus the CD variants. */
    public static final RegistryObject<Block> PLANT_FLOWER = BLOCKS.register("plant_flower",
        () -> new WasteVariantPlantBlock(plantProperties()));
    /** Old {@code plant_tall}: four variants, two blocks tall. */
    public static final RegistryObject<Block> PLANT_TALL = BLOCKS.register("plant_tall",
        () -> new WasteTallPlantBlock(plantProperties()));
    /** Old {@code plant_reeds}: three-segment reeds. */
    public static final RegistryObject<Block> PLANT_REEDS = BLOCKS.register("plant_reeds",
        () -> new WasteReedBlock(plantProperties()));

    // 1.20-native amethyst family. Radiant variants glow but deliberately do not emit a
    // radiation field yet, so they cannot feed an infinite sculk loop.
    public static final RegistryObject<Block> SCORCHED_AMETHYST_BLOCK =
        BLOCKS.register("scorched_amethyst_block", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> WASTE_AMETHYST_BLOCK =
        BLOCKS.register("waste_amethyst_block", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> RADIANT_AMETHYST_BLOCK =
        BLOCKS.register("radiant_amethyst_block", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)
                .lightLevel(state -> 7)));
    public static final RegistryObject<Block> BUDDING_WASTE_AMETHYST =
        BLOCKS.register("budding_waste_amethyst", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> BUDDING_RADIANT_AMETHYST =
        BLOCKS.register("budding_radiant_amethyst", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)
                .lightLevel(state -> 4)));
    public static final RegistryObject<Block> WASTE_AMETHYST_CLUSTER =
        BLOCKS.register("waste_amethyst_cluster", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)
                .noOcclusion().lightLevel(state -> 2)));
    public static final RegistryObject<Block> RADIANT_AMETHYST_CLUSTER =
        BLOCKS.register("radiant_amethyst_cluster", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_PURPLE)
                .noOcclusion().lightLevel(state -> 5)));

    // Calcite / limestone post-nuke family. Limestone itself is registered by the resource
    // module; these are the fallout-side transition blocks.
    public static final RegistryObject<Block> SCORCHED_CALCITE =
        BLOCKS.register("scorched_calcite", () -> new Block(
            ecologyStone(0.75F, 3.0F).mapColor(MapColor.TERRACOTTA_WHITE)));
    public static final RegistryObject<Block> WASTE_CALCITE =
        BLOCKS.register("waste_calcite", () -> new Block(
            ecologyStone(0.75F, 3.0F).mapColor(MapColor.TERRACOTTA_GRAY)));
    public static final RegistryObject<Block> SCORCHED_LIMESTONE =
        BLOCKS.register("scorched_limestone", () -> new Block(
            ecologyStone(5.0F, 10.0F).mapColor(MapColor.TERRACOTTA_WHITE)));
    public static final RegistryObject<Block> WASTE_LIMESTONE =
        BLOCKS.register("waste_limestone", () -> new Block(
            ecologyStone(5.0F, 10.0F).mapColor(MapColor.TERRACOTTA_GRAY)));

    // 1.20-native sculk radiation family (MVP: base, vein, catalyst; sensor/shrieker later).
    public static final RegistryObject<Block> IRRADIATED_SCULK =
        BLOCKS.register("irradiated_sculk", () -> new Block(
            ecologyStone(0.2F, 0.2F).mapColor(MapColor.COLOR_CYAN)
                .lightLevel(state -> 3)));
    public static final RegistryObject<Block> IRRADIATED_SCULK_VEIN =
        BLOCKS.register("irradiated_sculk_vein", () -> new IrradiatedSculkVeinBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .noCollission().instabreak().noOcclusion().lightLevel(state -> 2)
                .replaceable()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)));
    public static final RegistryObject<Block> IRRADIATED_SCULK_CATALYST =
        BLOCKS.register("irradiated_sculk_catalyst", () -> new Block(
            ecologyStone(1.5F, 3.0F).mapColor(MapColor.COLOR_CYAN)
                .lightLevel(state -> 3)));

    // --- 852 art/food pass: post-nuke molten crystal/sculk and giant produce -----------------
    /** Sellafield-style molten amethyst: radiation, walking hazard and fire. */
    public static final RegistryObject<Block> MOLTEN_AMETHYST =
        BLOCKS.register("molten_amethyst", () -> new SellafieldBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                .strength(5.0F, 6.0F).lightLevel(state -> 12).sound(SoundType.STONE),
            10.0F, 1, 2));
    /**
     * Molten sculk: a dark teal organic melt with cyan-green cracks, not a sellafield fire
     * block. Walking hazard only; no fire, lower light.
     */
    public static final RegistryObject<Block> MOLTEN_SCULK =
        BLOCKS.register("molten_sculk", () -> new RadioactiveStepBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .strength(5.0F, 6.0F).lightLevel(state -> 8).sound(SoundType.STONE),
            5 * 20, 1));

    public static final RegistryObject<Block> GIANT_APPLE = BLOCKS.register("giant_apple",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .strength(1.0F).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> GIANT_APPLE_SCHRABIDIUM =
        BLOCKS.register("giant_apple_schrabidium", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .strength(2.0F).lightLevel(state -> 10).sound(SoundType.STONE)));
    public static final RegistryObject<Block> GOLDEN_MELON = BLOCKS.register("golden_melon",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD)
            .strength(1.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> WILDFIRE_MELON = BLOCKS.register("wildfire_melon",
        () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
            .strength(1.0F).lightLevel(state -> 3).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> GIANT_MELON_SCHRABIDIUM =
        BLOCKS.register("giant_melon_schrabidium", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .strength(2.0F).lightLevel(state -> 10).sound(SoundType.WOOD)));

    /** Radioactive bamboo stalk: thin 2x2 column with matching collision. */
    public static final RegistryObject<Block> IRRADIATED_BAMBOO =
        BLOCKS.register("irradiated_bamboo", () -> new IrradiatedBambooBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                .strength(0.3F).sound(SoundType.WOOD).noOcclusion()
                .lightLevel(state -> 3)));
    /** Radioactive kelp head, with vanilla kelp growth and waterlogging. */
    public static final RegistryObject<Block> IRRADIATED_KELP =
        BLOCKS.register("irradiated_kelp", () -> new IrradiatedKelpBlock(
            plantProperties().lightLevel(state -> 2)));
    /** Radioactive kelp body, placed/grown below the head. */
    public static final RegistryObject<Block> IRRADIATED_KELP_PLANT =
        BLOCKS.register("irradiated_kelp_plant", () -> new IrradiatedKelpPlantBlock(
            plantProperties().lightLevel(state -> 2)));

    /** Giant pumpkin: pumpkin side/top on a cube_column. */
    public static final RegistryObject<Block> GIANT_PUMPKIN =
        BLOCKS.register("giant_pumpkin", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                .strength(1.0F).sound(SoundType.WOOD)));
    /** Giant carved pumpkin: vanilla orientable face on the front. */
    public static final RegistryObject<Block> GIANT_CARVED_PUMPKIN =
        BLOCKS.register("giant_carved_pumpkin", () -> new GiantCarvedPumpkinBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                .strength(1.0F).sound(SoundType.WOOD)));

    /** Non-solid fullbright SA flame; sets entities on fire. */
    public static final RegistryObject<Block> SA_FLAME =
        BLOCKS.register("sa_flame", () -> new SaFlameBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .noCollission().instabreak().noOcclusion().replaceable()
                .lightLevel(state -> 15).sound(SoundType.WOOL)));
    /** Cake-shaped block that detonates when right-clicked. */
    public static final RegistryObject<Block> EXPLOSION_CAKE =
        BLOCKS.register("explosion_cake", () -> new ExplosionCakeBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(0.5F).sound(SoundType.WOOL)));

    // --- permafrost variants of every overworld tree -------------------------------------
    public static final List<String> FROZEN_SPECIES = List.of(
        "oak", "birch", "spruce", "jungle", "acacia", "dark_oak", "mangrove", "cherry");
    public static final Map<String, RegistryObject<Block>> FROZEN_LOGS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Block>> FROZEN_LEAVES = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Block>> FROZEN_PLANKS_BY_SPECIES =
        new LinkedHashMap<>();

    static {
        for (String species : FROZEN_SPECIES) {
            FROZEN_LOGS.put(species, BLOCKS.register("frozen_" + species + "_log",
                () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(2.0F).sound(SoundType.WOOD))));
            FROZEN_LEAVES.put(species, BLOCKS.register("frozen_" + species + "_leaves",
                () -> new LeavesBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(0.2F).randomTicks()
                    .sound(SoundType.GRASS).noOcclusion()
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false))));
            FROZEN_PLANKS_BY_SPECIES.put(species, BLOCKS.register(
                "frozen_" + species + "_planks",
                () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(2.0F).sound(SoundType.WOOD))));
        }
    }

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        LegacyNukePlaceholders.registerBlocks();
        BLOCKS.register(bus);
    }
}
