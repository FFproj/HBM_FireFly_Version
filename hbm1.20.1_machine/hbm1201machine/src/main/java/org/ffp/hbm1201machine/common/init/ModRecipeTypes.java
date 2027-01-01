package org.ffp.hbm1201machine.common.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionRecipe;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.ffp.hbm1201machine.common.recipe.ArcFurnaceRecipe;
import org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;
import org.ffp.hbm1201machine.common.recipe.BreederRecipe;
import org.ffp.hbm1201machine.common.recipe.CompressorRecipe;
import org.ffp.hbm1201machine.common.recipe.CentrifugeRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.CrystallizerRecipe;
import org.ffp.hbm1201machine.common.recipe.CokerRecipe;
import org.ffp.hbm1201machine.common.recipe.CombinationRecipe;
import org.ffp.hbm1201machine.common.recipe.CrackingRecipe;
import org.ffp.hbm1201machine.common.recipe.CrucibleRecipe;
import org.ffp.hbm1201machine.common.recipe.CrushingRecipe;
import org.ffp.hbm1201machine.common.recipe.ElectrolysisRecipe;
import org.ffp.hbm1201machine.common.recipe.ElectrolyserMetalRecipe;
import org.ffp.hbm1201machine.common.recipe.FractionRecipe;
import org.ffp.hbm1201machine.common.recipe.GasCentrifugeRecipe;
import org.ffp.hbm1201machine.common.recipe.HydrotreatingRecipe;
import org.ffp.hbm1201machine.common.recipe.LiquefactionRecipe;
import org.ffp.hbm1201machine.common.recipe.MixerRecipe;
import org.ffp.hbm1201machine.common.recipe.PrecAssRecipe;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201machine.common.recipe.PyroOvenRecipe;
import org.ffp.hbm1201machine.common.recipe.ReformingRecipe;
import org.ffp.hbm1201machine.common.recipe.PurexRecipe;
import org.ffp.hbm1201machine.common.recipe.RefineryRecipe;
import org.ffp.hbm1201machine.common.recipe.RockMillRecipe;
import org.ffp.hbm1201machine.common.recipe.RotaryFurnaceRecipe;
import org.ffp.hbm1201machine.common.recipe.SilexRecipe;
import org.ffp.hbm1201machine.common.recipe.SupercomputerRecipe;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;
import org.ffp.hbm1201machine.common.recipe.SolderingRecipe;
import org.ffp.hbm1201machine.common.recipe.SolidificationRecipe;
import org.ffp.hbm1201machine.common.recipe.VacuumDistillRecipe;

/**
 * Machine-module recipe types (code-structure spec §11 / P1 #8). The crusher's ore→dust
 * conversion is a real data-driven recipe, so adding a crushable material is a JSON edit
 * instead of a Java edit. The recipe type and its serializer share the {@code crushing} id
 * across the two registries, matching the vanilla convention.
 */
public final class ModRecipeTypes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
        DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, Hbm1201machine.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Hbm1201machine.MODID);

    public static final RegistryObject<RecipeType<CrushingRecipe>> CRUSHING =
        RECIPE_TYPES.register("crushing", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "crushing")));

    public static final RegistryObject<RecipeSerializer<CrushingRecipe>> CRUSHING_SERIALIZER =
        RECIPE_SERIALIZERS.register("crushing", CrushingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ArcFurnaceRecipe>> ARC_FURNACE =
        RECIPE_TYPES.register("arc_furnace", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "arc_furnace")));

    public static final RegistryObject<RecipeSerializer<ArcFurnaceRecipe>> ARC_FURNACE_SERIALIZER =
        RECIPE_SERIALIZERS.register("arc_furnace", ArcFurnaceRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<PressRecipe>> PRESS =
        RECIPE_TYPES.register("press", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "press")));

    public static final RegistryObject<RecipeSerializer<PressRecipe>> PRESS_SERIALIZER =
        RECIPE_SERIALIZERS.register("press", PressRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CompressorRecipe>> COMPRESSOR =
        RECIPE_TYPES.register("compressor", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "compressor")));

    public static final RegistryObject<RecipeSerializer<CompressorRecipe>> COMPRESSOR_SERIALIZER =
        RECIPE_SERIALIZERS.register("compressor", CompressorRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<VacuumDistillRecipe>> VACUUM_DISTILL =
        RECIPE_TYPES.register("vacuum_distill", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "vacuum_distill")));

    public static final RegistryObject<RecipeSerializer<VacuumDistillRecipe>> VACUUM_DISTILL_SERIALIZER =
        RECIPE_SERIALIZERS.register("vacuum_distill", VacuumDistillRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<FractionRecipe>> FRACTION =
        RECIPE_TYPES.register("fraction", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "fraction")));

    public static final RegistryObject<RecipeSerializer<FractionRecipe>> FRACTION_SERIALIZER =
        RECIPE_SERIALIZERS.register("fraction", FractionRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<RefineryRecipe>> REFINERY =
        RECIPE_TYPES.register("refinery", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "refinery")));

    public static final RegistryObject<RecipeSerializer<RefineryRecipe>> REFINERY_SERIALIZER =
        RECIPE_SERIALIZERS.register("refinery", RefineryRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CrackingRecipe>> CRACKING =
        RECIPE_TYPES.register("cracking", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "cracking")));

    public static final RegistryObject<RecipeSerializer<CrackingRecipe>> CRACKING_SERIALIZER =
        RECIPE_SERIALIZERS.register("cracking", CrackingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ReformingRecipe>> REFORMING =
        RECIPE_TYPES.register("reforming", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "reforming")));

    public static final RegistryObject<RecipeSerializer<ReformingRecipe>> REFORMING_SERIALIZER =
        RECIPE_SERIALIZERS.register("reforming", ReformingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CokerRecipe>> COKER =
        RECIPE_TYPES.register("coker", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "coker")));

    public static final RegistryObject<RecipeSerializer<CokerRecipe>> COKER_SERIALIZER =
        RECIPE_SERIALIZERS.register("coker", CokerRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ElectrolysisRecipe>> ELECTROLYSIS =
        RECIPE_TYPES.register("electrolysis", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "electrolysis")));

    public static final RegistryObject<RecipeSerializer<ElectrolysisRecipe>> ELECTROLYSIS_SERIALIZER =
        RECIPE_SERIALIZERS.register("electrolysis", ElectrolysisRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ElectrolyserMetalRecipe>> ELECTROLYSER_METAL =
        RECIPE_TYPES.register("electrolyser_metal", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "electrolyser_metal")));

    public static final RegistryObject<RecipeSerializer<ElectrolyserMetalRecipe>> ELECTROLYSER_METAL_SERIALIZER =
        RECIPE_SERIALIZERS.register("electrolyser_metal", ElectrolyserMetalRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<HydrotreatingRecipe>> HYDROTREATING =
        RECIPE_TYPES.register("hydrotreating", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "hydrotreating")));

    public static final RegistryObject<RecipeSerializer<HydrotreatingRecipe>> HYDROTREATING_SERIALIZER =
        RECIPE_SERIALIZERS.register("hydrotreating", HydrotreatingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<LiquefactionRecipe>> LIQUEFACTION =
        RECIPE_TYPES.register("liquefaction", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "liquefaction")));

    public static final RegistryObject<RecipeSerializer<LiquefactionRecipe>> LIQUEFACTION_SERIALIZER =
        RECIPE_SERIALIZERS.register("liquefaction", LiquefactionRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<SolidificationRecipe>> SOLIDIFICATION =
        RECIPE_TYPES.register("solidification", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "solidification")));

    public static final RegistryObject<RecipeSerializer<SolidificationRecipe>> SOLIDIFICATION_SERIALIZER =
        RECIPE_SERIALIZERS.register("solidification", SolidificationRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<MixerRecipe>> MIXER =
        RECIPE_TYPES.register("mixer", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "mixer")));

    public static final RegistryObject<RecipeSerializer<MixerRecipe>> MIXER_SERIALIZER =
        RECIPE_SERIALIZERS.register("mixer", MixerRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ChemicalPlantRecipe>> CHEMICAL_PLANT =
        RECIPE_TYPES.register("chemical_plant", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "chemical_plant")));

    public static final RegistryObject<RecipeSerializer<ChemicalPlantRecipe>> CHEMICAL_PLANT_SERIALIZER =
        RECIPE_SERIALIZERS.register("chemical_plant", ChemicalPlantRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ArcWelderRecipe>> ARC_WELDER =
        RECIPE_TYPES.register("arc_welder", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "arc_welder")));

    public static final RegistryObject<RecipeSerializer<ArcWelderRecipe>> ARC_WELDER_SERIALIZER =
        RECIPE_SERIALIZERS.register("arc_welder", ArcWelderRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ShredderRecipe>> SHREDDER =
        RECIPE_TYPES.register("shredder", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "shredder")));

    public static final RegistryObject<RecipeSerializer<ShredderRecipe>> SHREDDER_SERIALIZER =
        RECIPE_SERIALIZERS.register("shredder", ShredderRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<AssemblyRecipe>> ASSEMBLY_MACHINE =
        RECIPE_TYPES.register("assembly_machine", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "assembly_machine")));

    public static final RegistryObject<RecipeSerializer<AssemblyRecipe>> ASSEMBLY_MACHINE_SERIALIZER =
        RECIPE_SERIALIZERS.register("assembly_machine", AssemblyRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<SolderingRecipe>> SOLDERING =
        RECIPE_TYPES.register("soldering", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "soldering")));

    public static final RegistryObject<RecipeSerializer<SolderingRecipe>> SOLDERING_SERIALIZER =
        RECIPE_SERIALIZERS.register("soldering", SolderingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<PyroOvenRecipe>> PYROOVEN =
        RECIPE_TYPES.register("pyrooven", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "pyrooven")));

    public static final RegistryObject<RecipeSerializer<PyroOvenRecipe>> PYROOVEN_SERIALIZER =
        RECIPE_SERIALIZERS.register("pyrooven", PyroOvenRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CombinationRecipe>> COMBINATION =
        RECIPE_TYPES.register("combination", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "combination")));

    public static final RegistryObject<RecipeSerializer<CombinationRecipe>> COMBINATION_SERIALIZER =
        RECIPE_SERIALIZERS.register("combination", CombinationRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<PrecAssRecipe>> PRECASS =
        RECIPE_TYPES.register("precass", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "precass")));

    public static final RegistryObject<RecipeSerializer<PrecAssRecipe>> PRECASS_SERIALIZER =
        RECIPE_SERIALIZERS.register("precass", PrecAssRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<BlastFurnaceRecipe>> BLAST_FURNACE =
        RECIPE_TYPES.register("blast_furnace", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "blast_furnace")));

    public static final RegistryObject<RecipeSerializer<BlastFurnaceRecipe>> BLAST_FURNACE_SERIALIZER =
        RECIPE_SERIALIZERS.register("blast_furnace", BlastFurnaceRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CentrifugeRecipe>> CENTRIFUGE =
        RECIPE_TYPES.register("centrifuge", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "centrifuge")));

    public static final RegistryObject<RecipeSerializer<CentrifugeRecipe>> CENTRIFUGE_SERIALIZER =
        RECIPE_SERIALIZERS.register("centrifuge", CentrifugeRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<GasCentrifugeRecipe>> GAS_CENTRIFUGE =
        RECIPE_TYPES.register("gas_centrifuge", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "gas_centrifuge")));

    public static final RegistryObject<RecipeSerializer<GasCentrifugeRecipe>> GAS_CENTRIFUGE_SERIALIZER =
        RECIPE_SERIALIZERS.register("gas_centrifuge", GasCentrifugeRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CrystallizerRecipe>> CRYSTALLIZER =
        RECIPE_TYPES.register("crystallizer", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "crystallizer")));

    public static final RegistryObject<RecipeSerializer<CrystallizerRecipe>> CRYSTALLIZER_SERIALIZER =
        RECIPE_SERIALIZERS.register("crystallizer", CrystallizerRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<RockMillRecipe>> ROCK_MILL =
        RECIPE_TYPES.register("rock_mill", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "rock_mill")));

    public static final RegistryObject<RecipeSerializer<RockMillRecipe>> ROCK_MILL_SERIALIZER =
        RECIPE_SERIALIZERS.register("rock_mill", RockMillRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<PurexRecipe>> PUREX =
        RECIPE_TYPES.register("purex", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "purex")));

    public static final RegistryObject<RecipeSerializer<PurexRecipe>> PUREX_SERIALIZER =
        RECIPE_SERIALIZERS.register("purex", PurexRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<SupercomputerRecipe>> SUPERCOMPUTER =
        RECIPE_TYPES.register("supercomputer", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "supercomputer")));

    public static final RegistryObject<RecipeSerializer<SupercomputerRecipe>> SUPERCOMPUTER_SERIALIZER =
        RECIPE_SERIALIZERS.register("supercomputer", SupercomputerRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<BreederRecipe>> BREEDER =
        RECIPE_TYPES.register("breeder", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "breeder")));

    public static final RegistryObject<RecipeSerializer<BreederRecipe>> BREEDER_SERIALIZER =
        RECIPE_SERIALIZERS.register("breeder", BreederRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<RotaryFurnaceRecipe>> ROTARY_FURNACE =
        RECIPE_TYPES.register("rotary_furnace", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "rotary_furnace")));

    public static final RegistryObject<RecipeSerializer<RotaryFurnaceRecipe>> ROTARY_FURNACE_SERIALIZER =
        RECIPE_SERIALIZERS.register("rotary_furnace", RotaryFurnaceRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<SilexRecipe>> SILEX =
        RECIPE_TYPES.register("silex", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "silex")));

    public static final RegistryObject<RecipeSerializer<SilexRecipe>> SILEX_SERIALIZER =
        RECIPE_SERIALIZERS.register("silex", SilexRecipe.Serializer::new);

    /** 1091: dynamic RBMK fuel-rod disassembly (stage pellets + empty rod remainder). */
    public static final RegistryObject<RecipeType<org.ffp.hbm1201machine.common.recipe
        .RbmkDisassemblyRecipe>> RBMK_DISASSEMBLY =
        RECIPE_TYPES.register("rbmk_disassembly",
            () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "rbmk_disassembly")));

    public static final RegistryObject<RecipeSerializer<org.ffp.hbm1201machine.common.recipe
        .RbmkDisassemblyRecipe>> RBMK_DISASSEMBLY_SERIALIZER =
        RECIPE_SERIALIZERS.register("rbmk_disassembly",
            org.ffp.hbm1201machine.common.recipe.RbmkDisassemblyRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<CrucibleRecipe>> CRUCIBLE =
        RECIPE_TYPES.register("crucible", () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "crucible")));

    public static final RegistryObject<RecipeSerializer<CrucibleRecipe>> CRUCIBLE_SERIALIZER =
        RECIPE_SERIALIZERS.register("crucible", CrucibleRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<org.ffp.hbm1201machine.common.recipe
        .ParticleAcceleratorRecipe>> PARTICLE_ACCELERATOR =
        RECIPE_TYPES.register("particle_accelerator",
            () -> RecipeType.simple(
                new ResourceLocation(Hbm1201machine.MODID, "particle_accelerator")));

    public static final RegistryObject<RecipeSerializer<org.ffp.hbm1201machine.common.recipe
        .ParticleAcceleratorRecipe>> PARTICLE_ACCELERATOR_SERIALIZER =
        RECIPE_SERIALIZERS.register("particle_accelerator",
            org.ffp.hbm1201machine.common.recipe.ParticleAcceleratorRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<AnvilSmithingRecipe>> ANVIL_SMITHING =
        RECIPE_TYPES.register("anvil_smithing",
            () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "anvil_smithing")));

    public static final RegistryObject<RecipeSerializer<AnvilSmithingRecipe>> ANVIL_SMITHING_SERIALIZER =
        RECIPE_SERIALIZERS.register("anvil_smithing", AnvilSmithingRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<AnvilConstructionRecipe>> ANVIL_CONSTRUCTION =
        RECIPE_TYPES.register("anvil_construction",
            () -> RecipeType.simple(new ResourceLocation(Hbm1201machine.MODID, "anvil_construction")));

    public static final RegistryObject<RecipeSerializer<AnvilConstructionRecipe>>
        ANVIL_CONSTRUCTION_SERIALIZER =
        RECIPE_SERIALIZERS.register("anvil_construction", AnvilConstructionRecipe.Serializer::new);

    private ModRecipeTypes() {}

    public static void register(IEventBus bus) {
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
    }
}
