package org.ffp.hbm1201nuclear.common.world;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201nuclear.common.init.ModBlocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared fallout conversion rules for the three former copies ({@code FalloutStomp},
 * {@code FalloutUnderGroundEntity}, {@code WasteConversion}).
 *
 * <p>P1 (2026-11-17) adds the 1.20 stone families the old tables never saw: deepslate belongs to
 * {@code DEEPSLATE_ORE_REPLACEABLES}, not {@code STONE_ORE_REPLACEABLES}, and tuff / calcite /
 * dripstone / mud are not in either. They get a short visual progression before the sellafite
 * bands:</p>
 *
 * <pre>
 * deepslate: scorched_deepslate (outer) -&gt; waste_deepslate (mid) -&gt; sellafield_* (inner)
 * tuff/calcite/dripstone: waste_tuff (outer/mid) -&gt; sellafield_* (inner)
 * sand: trinitite_glass (inner 40%) / trinitite (outer), 5% roll
 * snow: air; ice: water (the evaporation pass removes it inside the blast)
 * </pre>
 */
public final class FalloutRules {

    /** Deepslate outer ring starts here (fraction of the fallout radius). */
    private static final double DEEPSLATE_SCORCH = 0.60D;
    /** Deepslate/tuff contaminated ring starts here. */
    private static final double STONE_WASTE = 0.30D;
    /** Sand inside this fraction becomes glass instead of trinitite. */
    private static final double TRINITITE_GLASS_RADIUS = 0.40D;
    /** Old {@code FalloutConfigJSON} sand chance: 5%. */
    private static final int SAND_CHANCE = 20;

    private FalloutRules() {}

    /** Deepslate and its crafted variants. Do not use DEEPSLATE_ORE_REPLACEABLES: in 1.20 that
     * tag also contains tuff/calcite/smooth basalt, which belong to the tuff family here. */
    public static boolean isDeepslateFamily(BlockState state) {
        return state.is(Blocks.DEEPSLATE)
            || state.is(Blocks.COBBLED_DEEPSLATE)
            || state.is(Blocks.POLISHED_DEEPSLATE)
            || state.is(Blocks.DEEPSLATE_BRICKS)
            || state.is(Blocks.DEEPSLATE_TILES)
            || state.is(Blocks.CHISELED_DEEPSLATE)
            || state.is(Blocks.DEEPSLATE_BRICK_SLAB)
            || state.is(Blocks.DEEPSLATE_TILE_SLAB)
            || state.is(Blocks.DEEPSLATE_BRICK_STAIRS)
            || state.is(Blocks.DEEPSLATE_TILE_STAIRS);
    }

    /** Tuff, calcite and dripstone share one contaminated block. */
    public static boolean isTuffFamily(BlockState state) {
        return state.is(Blocks.TUFF) || state.is(Blocks.CALCITE)
            || state.is(Blocks.DRIPSTONE_BLOCK);
    }

    /** Any natural rock the fallout should treat as a solid stone layer. */
    public static boolean isRockLike(BlockState state) {
        return state.is(BlockTags.STONE_ORE_REPLACEABLES)
            || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
            || state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(Blocks.MUD) || state.is(Blocks.PACKED_MUD)
            || state.is(Blocks.MUD_BRICKS)
            || isDeepslateFamily(state) || isTuffFamily(state);
    }

    /**
     * Outer/mid transition block for a stone family, or {@code null} when the caller should use
     * the normal sellafite depth bands.
     */
    public static Block transitionStone(BlockState state, double dist, double scale) {
        if (scale <= 0.0D) return null;
        if (isDeepslateFamily(state)) {
            if (dist > DEEPSLATE_SCORCH * scale) return ModBlocks.SCORCHED_DEEPSLATE.get();
            if (dist > STONE_WASTE * scale) return ModBlocks.WASTE_DEEPSLATE.get();
            return null;
        }
        if (isTuffFamily(state)) {
            if (dist > STONE_WASTE * scale) return ModBlocks.WASTE_TUFF.get();
            return null;
        }
        if (state.is(BlockTags.BASE_STONE_NETHER)) {
            if (dist > STONE_WASTE * scale) return ModBlocks.WASTE_TUFF.get();
        }
        return null;
    }

    /** 5% sand melt: trinitite in the outer ring, glass in the hot inner disc. */
    public static Block sandTarget(BlockState state, double dist, double scale, RandomSource random) {
        if (random.nextInt(SAND_CHANCE) != 0) return null;
        if (dist < TRINITITE_GLASS_RADIUS * scale) {
            return ModBlocks.TRINITITE_GLASS.get();
        }
        return state.is(Blocks.RED_SAND)
            ? ModBlocks.WASTE_TRINITITE_RED.get()
            : ModBlocks.WASTE_TRINITITE.get();
    }

    /** Snow disappears; ice melts to water (the blast's evaporation pass then removes it). */
    public static Block snowIceTarget(BlockState state) {
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK)
            || state.is(Blocks.POWDER_SNOW)) {
            return Blocks.AIR;
        }
        if (state.is(BlockTags.ICE)) {
            return Blocks.WATER;
        }
        return null;
    }

    /** Bedrock and bedrock oil deposits become the unbreakable contaminated bedrock. */
    public static Block bedrockTarget(BlockState state) {
        if (state.is(Blocks.BEDROCK)) return ModBlocks.SELLAFIELD_BEDROCK.get();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !id.getNamespace().equals("hbm1201resource")) return null;
        String path = id.getPath();
        if (path.equals("ore_bedrock_oil")) {
            return ModBlocks.SELLAFIELD_BEDROCK.get();
        }
        return null;
    }

    /**
     * Old {@code FalloutConfigJSON} ore table (simplified to one block per outcome):
     * <ul>
     *   <li>coal (50%) -&gt; diamond : emerald = 3 : 2;</li>
     *   <li>lignite (20%) -&gt; diamond;</li>
     *   <li>beryllium -&gt; emerald;</li>
     *   <li>uranium/gneiss/nether uranium -&gt; schrabidium : scorched = 1 : 9;</li>
     *   <li>diamond -&gt; radgem.</li>
     * </ul>
     * Returns {@code null} when the block is not one of those ores.
     */
    public static Block oreTarget(BlockState state, RandomSource random) {
        return oreTarget(state, random, true);
    }

    /**
     * Same table, with the uranium → schrabidium roll optional. The multi purpose bomb's poison
     * powder uses old {@code wasteNoSchrab}, which leaves uranium ores scorched but never turns
     * them into schrabidium.
     */
    public static Block oreTarget(BlockState state, RandomSource random, boolean allowSchrab) {
        if (state.is(BlockTags.COAL_ORES)) {
            if (random.nextBoolean()) return null;
            return random.nextInt(5) < 3
                ? ModBlocks.ORE_SELLAFIELD_DIAMOND.get()
                : ModBlocks.ORE_SELLAFIELD_EMERALD.get();
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id != null && id.getNamespace().equals("hbm1201resource")) {
            switch (id.getPath()) {
                case "ore_lignite", "ore_lignite_deepslate" -> {
                    return random.nextInt(5) == 0
                        ? ModBlocks.ORE_SELLAFIELD_DIAMOND.get() : null;
                }
                case "ore_beryllium", "ore_beryllium_deepslate" -> {
                    return ModBlocks.ORE_SELLAFIELD_EMERALD.get();
                }
                case "ore_uranium", "ore_uranium_deepslate", "ore_gneiss_uranium" -> {
                    if (!allowSchrab) return null;
                    return uraniumOre(random, ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM.get(),
                        ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get());
                }
                case "ore_nether_uranium" -> {
                    if (!allowSchrab) return null;
                    Block schrabidium = ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation("hbm1201resource", "ore_nether_schrabidium"));
                    Block scorched = ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation("hbm1201resource", "ore_nether_uranium_scorched"));
                    if (schrabidium != null && scorched != null) {
                        return uraniumOre(random, schrabidium, scorched);
                    }
                    return null;
                }
                default -> {
                }
            }
        }
        if (state.is(BlockTags.DIAMOND_ORES)) {
            return ModBlocks.ORE_SELLAFIELD_RADGEM.get();
        }
        // Every other ported ore gets its own molten mineral block. This also covers the failed
        // 50% coal / 80% lignite rolls, so no ore is left un-melted.
        return moltenOre(state);
    }

    /** Old 1:9 schrabidium : scorched uranium weighting. */
    private static Block uraniumOre(RandomSource random, Block schrabidium, Block scorched) {
        return random.nextInt(10) == 0 ? schrabidium : scorched;
    }

    /**
     * Every ported resource ore maps to one canonical mineral; deepslate/nether/gneiss/depth
     * variants share the mineral's molten block.
     */
    private static final Map<String, String> ORE_MATERIALS = new HashMap<>();

    static {
        ore("ore_uranium", "uranium");
        ore("ore_uranium_scorched", "uranium");
        ore("ore_uranium_deepslate", "uranium");
        ore("ore_nether_uranium", "uranium");
        ore("ore_nether_uranium_scorched", "uranium");
        ore("ore_gneiss_uranium", "uranium");
        ore("ore_gneiss_uranium_scorched", "uranium");
        ore("ore_thorium", "thorium");
        ore("ore_thorium_deepslate", "thorium");
        ore("ore_titanium", "titanium");
        ore("ore_titanium_deepslate", "titanium");
        ore("ore_sulfur", "sulfur");
        ore("ore_nether_sulfur", "sulfur");
        ore("ore_sulfur_deepslate", "sulfur");
        ore("ore_niter", "niter");
        ore("ore_niter_deepslate", "niter");
        ore("ore_copper", "copper");
        ore("ore_gneiss_copper", "copper");
        ore("ore_copper_deepslate", "copper");
        ore("ore_tungsten", "tungsten");
        ore("ore_nether_tungsten", "tungsten");
        ore("ore_tungsten_deepslate", "tungsten");
        ore("ore_aluminium", "aluminium");
        ore("ore_aluminium_deepslate", "aluminium");
        ore("ore_fluorite", "fluorite");
        ore("ore_fluorite_deepslate", "fluorite");
        ore("ore_lead", "lead");
        ore("ore_lead_deepslate", "lead");
        ore("ore_schrabidium", "schrabidium");
        ore("ore_nether_schrabidium", "schrabidium");
        ore("ore_gneiss_schrabidium", "schrabidium");
        ore("ore_beryllium", "beryllium");
        ore("ore_beryllium_deepslate", "beryllium");
        ore("ore_lignite", "lignite");
        ore("ore_lignite_deepslate", "lignite");
        ore("ore_asbestos", "asbestos");
        ore("ore_asbestos_deepslate", "asbestos");
        ore("ore_gneiss_asbestos", "asbestos");
        ore("ore_nether_coal", "coal");
        ore("ore_nether_plutonium", "plutonium");
        ore("ore_nether_fire", "phosphorus");
        ore("ore_cobalt", "cobalt");
        ore("ore_nether_cobalt", "cobalt");
        ore("ore_cobalt_deepslate", "cobalt");
        ore("ore_gneiss_iron", "iron");
        ore("ore_gneiss_gold", "gold");
        ore("ore_gneiss_lithium", "lithium");
        ore("ore_rare", "rare");
        ore("ore_gneiss_rare", "rare");
        ore("ore_rare_deepslate", "rare");
        ore("ore_cinnebar", "cinnebar");
        ore("ore_depth_cinnebar", "cinnebar");
        ore("ore_cinnebar_deepslate", "cinnebar");
        ore("ore_depth_zirconium", "zirconium");
        ore("ore_depth_borax", "borax");
        ore("ore_depth_nether_neodymium", "neodymium");
        ore("ore_alexandrite", "alexandrite");
        ore("ore_australium", "australium");
        ore("ore_coltan", "coltan");
        ore("ore_tikite", "tikite");
        ore("ore_tektite_osmiridium", "osmiridium");
    }

    private static void ore(String id, String material) {
        ORE_MATERIALS.put(id, material);
    }

    /** Molten ore variant for a resource ore, or {@code null} for non-ore blocks. */
    private static Block moltenOre(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !id.getNamespace().equals("hbm1201resource")) return null;
        String material = ORE_MATERIALS.get(id.getPath());
        if (material == null) return null;
        var block = ModBlocks.SELLAFIELD_ORES.get(material);
        return block == null ? null : block.get();
    }
}
