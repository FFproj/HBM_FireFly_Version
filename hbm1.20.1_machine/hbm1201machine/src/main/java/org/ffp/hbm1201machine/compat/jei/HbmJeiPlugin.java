package org.ffp.hbm1201machine.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.material.MaterialItems;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201resource.common.item.LegacyStampItem;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.config.FeatureConfig;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.init.ModMenus;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.machine.behavior.ArcFurnaceBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyMachineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.BreederBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.CentrifugeBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceCombinationBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PrecAssBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.ShredderBehavior;
import org.ffp.hbm1201machine.common.network.MachineFillSpecs;
import org.ffp.hbm1201machine.common.menu.ArcFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.AssemblyFactoryMenu;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.menu.BlastFurnaceMenu;
import org.ffp.hbm1201machine.common.menu.BreederMenu;
import org.ffp.hbm1201machine.common.menu.CentrifugeMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.menu.CrystallizerMenu;
import org.ffp.hbm1201machine.common.menu.ElectricPressMenu;
import org.ffp.hbm1201machine.common.menu.ElectrolyserMetalMenu;
import org.ffp.hbm1201machine.common.menu.FurnaceCombinationMenu;
import org.ffp.hbm1201machine.common.menu.MachinePressMenu;
import org.ffp.hbm1201machine.common.menu.PrecAssMenu;
import org.ffp.hbm1201machine.common.menu.ShredderMenu;
import org.ffp.hbm1201machine.common.menu.SolderingStationMenu;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;
import org.ffp.hbm1201machine.common.recipe.AnvilConstructionRecipe;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.ffp.hbm1201machine.common.recipe.ArcWelderRecipe;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.BlastFurnaceRecipe;
import org.ffp.hbm1201machine.common.recipe.BreederRecipe;
import org.ffp.hbm1201machine.common.recipe.CentrifugeRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.CokerRecipe;
import org.ffp.hbm1201machine.common.recipe.CombinationRecipe;
import org.ffp.hbm1201machine.common.recipe.CompressorRecipe;
import org.ffp.hbm1201machine.common.recipe.CrackingRecipe;
import org.ffp.hbm1201machine.common.recipe.CrushingRecipe;
import org.ffp.hbm1201machine.common.recipe.CrucibleRecipe;
import org.ffp.hbm1201machine.common.recipe.CrystallizerRecipe;
import org.ffp.hbm1201machine.common.recipe.ElectrolysisRecipe;
import org.ffp.hbm1201machine.common.recipe.ElectrolyserMetalRecipe;
import org.ffp.hbm1201machine.common.recipe.FoundryCastListing;
import org.ffp.hbm1201machine.common.recipe.FractionRecipe;
import org.ffp.hbm1201machine.common.recipe.GasCentrifugeRecipe;
import org.ffp.hbm1201machine.common.recipe.HydrotreatingRecipe;
import org.ffp.hbm1201machine.common.recipe.LiquefactionRecipe;
import org.ffp.hbm1201machine.common.recipe.MixerRecipe;
import org.ffp.hbm1201machine.common.recipe.ParticleAcceleratorRecipe;
import org.ffp.hbm1201machine.common.recipe.PrecAssRecipe;
import org.ffp.hbm1201machine.common.recipe.PurexRecipe;
import org.ffp.hbm1201machine.common.recipe.PyroOvenRecipe;
import org.ffp.hbm1201machine.common.recipe.ReformingRecipe;
import org.ffp.hbm1201machine.common.recipe.RefineryRecipe;
import org.ffp.hbm1201machine.common.recipe.RockMillRecipe;
import org.ffp.hbm1201machine.common.recipe.RotaryFurnaceRecipe;
import org.ffp.hbm1201machine.common.recipe.RbmkDisassemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.SilexRecipe;
import org.ffp.hbm1201machine.common.recipe.SolderingRecipe;
import org.ffp.hbm1201machine.common.recipe.SupercomputerRecipe;
import org.ffp.hbm1201machine.common.recipe.PressRecipe;
import org.ffp.hbm1201machine.common.recipe.ShredderRecipe;
import org.ffp.hbm1201machine.common.recipe.SolidificationRecipe;
import org.ffp.hbm1201machine.common.recipe.VacuumDistillRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * JEI plugin (soft dependency). Arc furnace has a dedicated category; the other item-in /
 * item-out machines share {@link ItemMachineCategory}.
 */
@JeiPlugin
public final class HbmJeiPlugin implements IModPlugin {

    public static final ResourceLocation UID =
        new ResourceLocation(Hbm1201machine.MODID, "jei_plugin");

    /** Player inventory + hotbar slots at the end of every machine menu. */
    private static final int PLAYER_INV_COUNT = 36;

    private static IJeiRuntime runtime;

    private static final RecipeType<CrushingRecipe> CRUSHING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "crushing", CrushingRecipe.class);
    private static final RecipeType<PressRecipe> PRESS_JEI =
        RecipeType.create(Hbm1201machine.MODID, "press", PressRecipe.class);
    private static final RecipeType<ShredderRecipe> SHREDDER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "shredder", ShredderRecipe.class);
    private static final RecipeType<CompressorRecipe> COMPRESSOR_JEI =
        RecipeType.create(Hbm1201machine.MODID, "compressor", CompressorRecipe.class);
    private static final RecipeType<SolidificationRecipe> SOLIDIFIER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "solidifier", SolidificationRecipe.class);
    private static final RecipeType<CrystallizerRecipe> CRYSTALLIZER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "crystallizer", CrystallizerRecipe.class);
    private static final RecipeType<VacuumDistillRecipe> VACUUM_DISTILL_JEI =
        RecipeType.create(Hbm1201machine.MODID, "vacuum_distill", VacuumDistillRecipe.class);
    private static final RecipeType<FractionRecipe> FRACTION_JEI =
        RecipeType.create(Hbm1201machine.MODID, "fraction", FractionRecipe.class);
    private static final RecipeType<RefineryRecipe> REFINERY_JEI =
        RecipeType.create(Hbm1201machine.MODID, "refinery", RefineryRecipe.class);
    private static final RecipeType<CrackingRecipe> CRACKING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "cracking", CrackingRecipe.class);
    private static final RecipeType<ReformingRecipe> REFORMING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "reforming", ReformingRecipe.class);
    private static final RecipeType<CokerRecipe> COKER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "coker", CokerRecipe.class);
    private static final RecipeType<HydrotreatingRecipe> HYDROTREATING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "hydrotreating", HydrotreatingRecipe.class);
    private static final RecipeType<LiquefactionRecipe> LIQUEFACTION_JEI =
        RecipeType.create(Hbm1201machine.MODID, "liquefaction", LiquefactionRecipe.class);
    private static final RecipeType<ElectrolysisRecipe> ELECTROLYSIS_JEI =
        RecipeType.create(Hbm1201machine.MODID, "electrolysis", ElectrolysisRecipe.class);
    private static final RecipeType<ElectrolyserMetalRecipe> ELECTROLYSER_METAL_JEI =
        RecipeType.create(Hbm1201machine.MODID, "electrolyser_metal",
            ElectrolyserMetalRecipe.class);
    private static final RecipeType<MixerRecipe> MIXER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "mixer", MixerRecipe.class);
    private static final RecipeType<ChemicalPlantRecipe> CHEMICAL_PLANT_JEI =
        RecipeType.create(Hbm1201machine.MODID, "chemical_plant", ChemicalPlantRecipe.class);
    private static final RecipeType<ArcWelderRecipe> ARC_WELDER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "arc_welder", ArcWelderRecipe.class);
    private static final RecipeType<SolderingRecipe> SOLDERING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "soldering", SolderingRecipe.class);
    private static final RecipeType<AssemblyRecipe> ASSEMBLY_JEI =
        RecipeType.create(Hbm1201machine.MODID, "assembly_machine", AssemblyRecipe.class);
    private static final RecipeType<PrecAssRecipe> PRECASS_JEI =
        RecipeType.create(Hbm1201machine.MODID, "precass", PrecAssRecipe.class);
    private static final RecipeType<BlastFurnaceRecipe> BLAST_FURNACE_JEI =
        RecipeType.create(Hbm1201machine.MODID, "blast_furnace", BlastFurnaceRecipe.class);
    private static final RecipeType<BreederRecipe> BREEDER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "breeder", BreederRecipe.class);
    private static final RecipeType<CentrifugeRecipe> CENTRIFUGE_JEI =
        RecipeType.create(Hbm1201machine.MODID, "centrifuge", CentrifugeRecipe.class);
    private static final RecipeType<GasCentrifugeRecipe> GAS_CENTRIFUGE_JEI =
        RecipeType.create(Hbm1201machine.MODID, "gas_centrifuge", GasCentrifugeRecipe.class);
    private static final RecipeType<RockMillRecipe> ROCK_MILL_JEI =
        RecipeType.create(Hbm1201machine.MODID, "rock_mill", RockMillRecipe.class);
    private static final RecipeType<SupercomputerRecipe> SUPERCOMPUTER_JEI =
        RecipeType.create(Hbm1201machine.MODID, "supercomputer", SupercomputerRecipe.class);
    private static final RecipeType<PyroOvenRecipe> PYROOVEN_JEI =
        RecipeType.create(Hbm1201machine.MODID, "pyrooven", PyroOvenRecipe.class);
    private static final RecipeType<CombinationRecipe> COMBINATION_JEI =
        RecipeType.create(Hbm1201machine.MODID, "combination", CombinationRecipe.class);
    private static final RecipeType<RotaryFurnaceRecipe> ROTARY_FURNACE_JEI =
        RecipeType.create(Hbm1201machine.MODID, "rotary_furnace", RotaryFurnaceRecipe.class);
    private static final RecipeType<SilexRecipe> SILEX_JEI =
        RecipeType.create(Hbm1201machine.MODID, "silex", SilexRecipe.class);
    private static final RecipeType<CrucibleRecipe> CRUCIBLE_JEI =
        RecipeType.create(Hbm1201machine.MODID, "crucible", CrucibleRecipe.class);
    private static final RecipeType<PurexRecipe> PUREX_JEI =
        RecipeType.create(Hbm1201machine.MODID, "purex", PurexRecipe.class);
    private static final RecipeType<ParticleAcceleratorRecipe> PARTICLE_ACCELERATOR_JEI =
        RecipeType.create(Hbm1201machine.MODID, "particle_accelerator",
            ParticleAcceleratorRecipe.class);
    private static final RecipeType<AnvilSmithingRecipe> ANVIL_SMITHING_JEI =
        RecipeType.create(Hbm1201machine.MODID, "anvil_smithing", AnvilSmithingRecipe.class);
    private static final RecipeType<AnvilConstructionRecipe> ANVIL_CONSTRUCTION_JEI =
        RecipeType.create(Hbm1201machine.MODID, "anvil_construction",
            AnvilConstructionRecipe.class);
    private static final RecipeType<RbmkDisassemblyRecipe> RBMK_DISASSEMBLY_JEI =
        RecipeType.create(Hbm1201machine.MODID, "rbmk_disassembly",
            RbmkDisassemblyRecipe.class);
    /** 1099: synthetic foundry casting recipes (mold x material), not a datapack recipe type. */
    private static final RecipeType<FoundryCastListing.Entry> FOUNDRY_CAST_JEI =
        RecipeType.create(Hbm1201machine.MODID, "foundry_cast", FoundryCastListing.Entry.class);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** JEI runtime once available, or {@code null} before JEI finishes loading. */
    public static IJeiRuntime runtime() {
        return runtime;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
            new ArcFurnaceCategory(helper),
            crushing(helper),
            press(helper),
            shredder(helper),
            compressor(helper),
            solidifier(helper),
            crystallizer(helper),
            vacuumDistill(helper),
            fraction(helper),
            refinery(helper),
            cracking(helper),
            reforming(helper),
            coker(helper),
            hydrotreating(helper),
            liquefaction(helper),
            electrolysis(helper),
            electrolyserMetal(helper),
            mixer(helper),
            chemicalPlant(helper),
            arcWelder(helper),
            soldering(helper),
            assembly(helper),
            precass(helper),
            blastFurnace(helper),
            breeder(helper),
            centrifuge(helper),
            gasCentrifuge(helper),
            rockMill(helper),
            supercomputer(helper),
            pyroOven(helper),
            combination(helper),
            rotaryFurnace(helper),
            silex(helper),
            crucible(helper),
            purex(helper),
            particleAccelerator(helper),
            anvilSmithing(helper),
            anvilConstruction(helper),
            rbmkDisassembly(helper),
            foundryCast(helper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registerInfo(registration);
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addRecipes(ArcFurnaceCategory.TYPE,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ARC_FURNACE.get()));
        registration.addRecipes(CRUSHING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRUSHING.get()));
        registration.addRecipes(PRESS_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PRESS.get()));
        registration.addRecipes(SHREDDER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SHREDDER.get()));
        registration.addRecipes(COMPRESSOR_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COMPRESSOR.get()));
        registration.addRecipes(SOLIDIFIER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SOLIDIFICATION.get()));
        registration.addRecipes(CRYSTALLIZER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTALLIZER.get()));
        registration.addRecipes(VACUUM_DISTILL_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.VACUUM_DISTILL.get()));
        registration.addRecipes(FRACTION_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.FRACTION.get()));
        registration.addRecipes(REFINERY_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.REFINERY.get()));
        registration.addRecipes(CRACKING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRACKING.get()));
        registration.addRecipes(REFORMING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.REFORMING.get()));
        registration.addRecipes(COKER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COKER.get()));
        registration.addRecipes(HYDROTREATING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.HYDROTREATING.get()));
        registration.addRecipes(LIQUEFACTION_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.LIQUEFACTION.get()));
        registration.addRecipes(ELECTROLYSIS_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ELECTROLYSIS.get()));
        registration.addRecipes(ELECTROLYSER_METAL_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ELECTROLYSER_METAL.get()));
        registration.addRecipes(MIXER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.MIXER.get()));
        registration.addRecipes(CHEMICAL_PLANT_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CHEMICAL_PLANT.get()));
        registration.addRecipes(ARC_WELDER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ARC_WELDER.get()));
        registration.addRecipes(SOLDERING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SOLDERING.get()));
        registration.addRecipes(ASSEMBLY_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ASSEMBLY_MACHINE.get()));
        registration.addRecipes(PRECASS_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PRECASS.get()));
        registration.addRecipes(BLAST_FURNACE_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BLAST_FURNACE.get()));
        registration.addRecipes(BREEDER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BREEDER.get()));
        registration.addRecipes(CENTRIFUGE_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CENTRIFUGE.get()));
        registration.addRecipes(GAS_CENTRIFUGE_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.GAS_CENTRIFUGE.get()));
        registration.addRecipes(ROCK_MILL_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ROCK_MILL.get()));
        registration.addRecipes(SUPERCOMPUTER_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SUPERCOMPUTER.get()));
        registration.addRecipes(PYROOVEN_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PYROOVEN.get()));
        registration.addRecipes(COMBINATION_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COMBINATION.get()));
        registration.addRecipes(ROTARY_FURNACE_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ROTARY_FURNACE.get()));
        registration.addRecipes(SILEX_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SILEX.get()));
        registration.addRecipes(CRUCIBLE_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRUCIBLE.get()));
        registration.addRecipes(PUREX_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PUREX.get()));
        registration.addRecipes(PARTICLE_ACCELERATOR_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PARTICLE_ACCELERATOR.get()));
        registration.addRecipes(ANVIL_SMITHING_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ANVIL_SMITHING.get()));
        registration.addRecipes(ANVIL_CONSTRUCTION_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ANVIL_CONSTRUCTION.get()));
        registration.addRecipes(RBMK_DISASSEMBLY_JEI,
            level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.RBMK_DISASSEMBLY.get()));
        // 1099: casting is a runtime mold x material rule set, so expose it as synthetic recipes.
        registration.addRecipes(FOUNDRY_CAST_JEI, FoundryCastListing.build());
    }

    /**
     * Item info pages for gear whose function is not visible from its recipe: radiation meters,
     * protection, medical items, machine tools and the vending-machine economy. Uses/recipes are
     * searched automatically by JEI; this adds the "Info" tab.
     */
    private static void registerInfo(IRecipeRegistration registration) {
        info(registration, "hbm1201nuclear:geiger_counter", "jei.hbm1201machine.info.geiger_counter");
        info(registration, "hbm1201nuclear:dosimeter", "jei.hbm1201machine.info.dosimeter");
        for (String piece : new String[]{
            "hazmat_helmet", "hazmat_plate", "hazmat_legs", "hazmat_boots",
            "hazmat_helmet_red", "hazmat_plate_red", "hazmat_legs_red", "hazmat_boots_red",
            "hazmat_helmet_grey", "hazmat_plate_grey", "hazmat_legs_grey", "hazmat_boots_grey",
            "hazmat_paa_helmet", "hazmat_paa_plate", "hazmat_paa_legs", "hazmat_paa_boots"}) {
            info(registration, "hbm1201nuclear:" + piece, "jei.hbm1201machine.info.hazmat");
        }
        info(registration, "hbm1201nuclear:gas_mask", "jei.hbm1201machine.info.gas_mask");
        info(registration, "hbm1201nuclear:gas_mask_filter", "jei.hbm1201machine.info.gas_mask_filter");
        info(registration, "hbm1201nuclear:radaway", "jei.hbm1201machine.info.radaway");
        info(registration, "hbm1201nuclear:radx", "jei.hbm1201machine.info.radx");
        info(registration, "hbm1201nuclear:coin_token", "jei.hbm1201machine.info.coin_token");
        info(registration, "hbm1201nuclear:vending_machine", "jei.hbm1201machine.info.vending_machine");
        info(registration, "hbm1201resource:wrench", "jei.hbm1201machine.info.wrench");
        info(registration, "hbm1201resource:screwdriver", "jei.hbm1201machine.info.screwdriver");
        info(registration, "hbm1201resource:hand_drill", "jei.hbm1201machine.info.hand_drill");
        info(registration, "hbm1201machine:key", "jei.hbm1201machine.info.key");
        // Desh tool variants share the base tools' behaviour.
        info(registration, "hbm1201resource:screwdriver_desh",
            "jei.hbm1201machine.info.screwdriver");
        info(registration, "hbm1201resource:hand_drill_desh", "jei.hbm1201machine.info.hand_drill");
        // Fluid plumbing tools and the GUI-less crusher.
        info(registration, "hbm1201machine:fluid_identifier",
            "jei.hbm1201machine.info.fluid_identifier");
        info(registration, "hbm1201machine:fluid_configurator",
            "jei.hbm1201machine.info.fluid_configurator");
        info(registration, "hbm1201machine:crusher", "jei.hbm1201machine.info.crusher");
        // Machines with the shared recipe-selection panel.
        for (String machine : new String[]{
            "machine_assembly_machine", "machine_chemical_plant", "machine_chemical_factory",
            "machine_assembly_factory", "machine_crucible"}) {
            info(registration, "hbm1201machine:" + machine,
                "jei.hbm1201machine.info.recipe_panel");
        }
    }

    private static void info(IRecipeRegistration registration, String itemId, String key) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        if (item == null) return;
        ItemStack stack = new ItemStack(item);
        if (!FeatureConfig.isCreativeVisible(stack)) return;
        registration.addIngredientInfo(stack, VanillaTypes.ITEM_STACK,
            Component.translatable(key));
    }

    /** Skips catalysts for content hidden by the feature config (分析/1031). */
    private record FilteredCatalystRegistration(IRecipeCatalystRegistration delegate)
        implements IRecipeCatalystRegistration {

        @Override
        public IIngredientManager getIngredientManager() {
            return delegate.getIngredientManager();
        }

        @Override
        public IJeiHelpers getJeiHelpers() {
            return delegate.getJeiHelpers();
        }

        @Override
        public <T> void addRecipeCatalyst(IIngredientType<T> ingredientType, T ingredient,
                                          RecipeType<?>... recipeTypes) {
            if (ingredient instanceof ItemStack stack
                && !FeatureConfig.isCreativeVisible(stack)) {
                return;
            }
            delegate.addRecipeCatalyst(ingredientType, ingredient, recipeTypes);
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration = new FilteredCatalystRegistration(registration);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_arc_furnace").get()),
            ArcFurnaceCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRUSHER.get()), CRUSHING_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_press").get()), PRESS_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_epress").get()), PRESS_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_shredder").get()), SHREDDER_JEI);
        ItemStack compressor = new ItemStack(ModBlocks.MACHINES.get("machine_compressor").get());
        registration.addRecipeCatalyst(compressor, COMPRESSOR_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_solidifier").get()), SOLIDIFIER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_crystallizer").get()), CRYSTALLIZER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_vacuum_distill").get()), VACUUM_DISTILL_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_fraction_tower").get()), FRACTION_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_refinery").get()), REFINERY_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_catalytic_cracker").get()), CRACKING_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_catalytic_reformer").get()), REFORMING_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_coker").get()), COKER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_hydrotreater").get()), HYDROTREATING_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_liquefactor").get()), LIQUEFACTION_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_electrolyser").get()), ELECTROLYSIS_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_electrolyser").get()),
            ELECTROLYSER_METAL_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_mixer").get()), MIXER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_chemical_plant").get()), CHEMICAL_PLANT_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_chemical_factory").get()),
            CHEMICAL_PLANT_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_arc_welder").get()), ARC_WELDER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_soldering_station").get()), SOLDERING_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_assembly_machine").get()), ASSEMBLY_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_assembly_factory").get()),
            ASSEMBLY_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_precass").get()), PRECASS_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_blast_furnace").get()), BLAST_FURNACE_JEI);
        // The difurnaces also run blast-furnace recipes.
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_difurnace").get()), BLAST_FURNACE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_difurnace_rtg").get()),
            BLAST_FURNACE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_reactor_breeding").get()), BREEDER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_centrifuge").get()), CENTRIFUGE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_gascent").get()), GAS_CENTRIFUGE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_rockmill").get()), ROCK_MILL_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_supercomputer").get()), SUPERCOMPUTER_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_pyrooven").get()), PYROOVEN_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("furnace_combination").get()), COMBINATION_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_rotary_furnace").get()), ROTARY_FURNACE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_silex").get()), SILEX_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_crucible").get()), CRUCIBLE_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_purex").get()), PUREX_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.PA_SOURCE.get()), PARTICLE_ACCELERATOR_JEI);
        for (var anvil : org.ffp.hbm1201nuclear.common.init.ModBlocks.ANVILS.values()) {
            ItemStack stack = new ItemStack(anvil.get());
            registration.addRecipeCatalyst(stack, ANVIL_SMITHING_JEI);
            registration.addRecipeCatalyst(stack.copy(), ANVIL_CONSTRUCTION_JEI);
        }
        registration.addRecipeCatalyst(new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE),
            RBMK_DISASSEMBLY_JEI);
        // 1099: casting stations (small mold block, basin for large molds, strand caster).
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("foundry_mold").get()), FOUNDRY_CAST_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("foundry_basin").get()), FOUNDRY_CAST_JEI);
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.MACHINES.get("machine_strand_caster").get()), FOUNDRY_CAST_JEI);
    }

    /**
     * JEI's "+" button moves the recipe inputs from the player inventory into the machine.
     *
     * <p>Slot numbers are menu slot indices: every machine menu adds its machine slots first, so
     * the player inventory starts at the machine slot count. Only categories whose inputs are all
     * items are wired here — JEI's basic transfer cannot fill a fluid tank, so fluid-input
     * categories are deliberately left alone. Each category lists its input views in the same
     * order as the menu slots below (one item view for these machines).
     */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
            CentrifugeMenu.class, ModMenus.CENTRIFUGE.get(), CENTRIFUGE_JEI,
            CentrifugeBehavior.INPUT, 1, CentrifugeMenu.MACHINE_SLOTS, PLAYER_INV_COUNT);
        registration.addRecipeTransferHandler(
            ShredderMenu.class, ModMenus.SHREDDER.get(), SHREDDER_JEI,
            ShredderBehavior.INPUT_START, 1, ShredderMenu.MACHINE_SLOTS, PLAYER_INV_COUNT);
        registration.addRecipeTransferHandler(
            ArcFurnaceMenu.class, ModMenus.ARC_FURNACE.get(), ArcFurnaceCategory.TYPE,
            ArcFurnaceMenu.INPUT_START, 1, ArcFurnaceBehavior.SLOT_COUNT, PLAYER_INV_COUNT);
        registration.addRecipeTransferHandler(
            BreederMenu.class, ModMenus.BREEDER.get(), BREEDER_JEI,
            BreederBehavior.INPUT, 1, BreederMenu.MACHINE_SLOTS, PLAYER_INV_COUNT);
        // Menu slot 0/1 are the upper/lower inputs (the menu adds them first), menu slot 2 is the
        // fuel slot, which must not be a transfer target. The recipe accepts either order.
        registration.addRecipeTransferHandler(
            BlastFurnaceMenu.class, ModMenus.BLAST_FURNACE.get(), BLAST_FURNACE_JEI,
            0, 2, BlastFurnaceMenu.MACHINE_SLOTS, PLAYER_INV_COUNT);
        registration.addRecipeTransferHandler(
            FurnaceCombinationMenu.class, ModMenus.FURNACE_COMBINATION.get(), COMBINATION_JEI,
            FurnaceCombinationBehavior.INPUT, 1, FurnaceCombinationMenu.MACHINE_SLOTS,
            PLAYER_INV_COUNT);
        // Metal electrolysis: battery + two upgrades are added before the ore slot (menu slot 3).
        registration.addRecipeTransferHandler(
            ElectrolyserMetalMenu.class, ModMenus.ELECTROLYSER_METAL.get(), ELECTROLYSER_METAL_JEI,
            3, 1, ElectrolyserMetalMenu.MACHINE_SLOTS, PLAYER_INV_COUNT);
        // Crystallizer: only recipes without a fluid input can be transferred (fluid views would
        // make the generic transfer report missing items).
        registration.addRecipeTransferHandler(new MachineTransferInfo<>(
            CrystallizerMenu.class, ModMenus.CRYSTALLIZER.get(), CRYSTALLIZER_JEI,
            0, 1, CrystallizerMenu.MACHINE_SLOTS, PLAYER_INV_COUNT,
            (menu, recipe) -> recipe.fluidId().isEmpty()));
        // Press: the recipe also needs its matching stamp installed; only then can "+" fill the
        // input slot. With the wrong/missing stamp the transfer button stays unavailable.
        registration.addRecipeTransferHandler(new MachineTransferInfo<>(
            ElectricPressMenu.class, ModMenus.ELECTRIC_PRESS.get(), PRESS_JEI,
            ElectricPressMenu.INPUT_SLOT, 1, ElectricPressMenu.MACHINE_SLOTS, PLAYER_INV_COUNT,
            (menu, recipe) -> menu.stampStack().getItem() instanceof LegacyStampItem stamp
                && stamp.stampType() == recipe.stamp()));
        registration.addRecipeTransferHandler(new MachineTransferInfo<>(
            MachinePressMenu.class, ModMenus.MACHINE_PRESS.get(), PRESS_JEI,
            MachinePressMenu.INPUT_SLOT, 1, MachinePressMenu.MACHINE_SLOTS, PLAYER_INV_COUNT,
            (menu, recipe) -> menu.stampStack().getItem() instanceof LegacyStampItem stamp
                && stamp.stampType() == recipe.stamp()));
        // Count-based machines use the shared fill handler (recipe id packet + server re-resolve).
        registration.addRecipeTransferHandler(new MachineFillTransferHandler<>(
            registration.getTransferHelper(), AssemblyMachineMenu.class,
            ModMenus.ASSEMBLY_MACHINE.get(), ASSEMBLY_JEI,
            AssemblyMachineBehavior.INPUT_START, AssemblyMachineBehavior.INPUT_COUNT,
            AssemblyMachineMenu.MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.assembly(recipe)), ASSEMBLY_JEI);
        // The same count-aware fill for the other count-based machines. The recipe-id packet is
        // shared; the server picks the slot range from the open menu.
        registration.addRecipeTransferHandler(new MachineFillTransferHandler<>(
            registration.getTransferHelper(), PrecAssMenu.class, ModMenus.PRECASS.get(),
            PRECASS_JEI, PrecAssBehavior.INPUT_START, PrecAssBehavior.INPUT_COUNT,
            PrecAssMenu.MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.precass(recipe)), PRECASS_JEI);
        registration.addRecipeTransferHandler(new MachineFillTransferHandler<>(
            registration.getTransferHelper(), SolderingStationMenu.class,
            ModMenus.SOLDERING_STATION.get(), SOLDERING_JEI, 0, 6,
            SolderingStationMenu.MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.soldering(recipe)), SOLDERING_JEI);
        registration.addRecipeTransferHandler(new MachineFillTransferHandler<>(
            registration.getTransferHelper(), ChemicalPlantMenu.class,
            ModMenus.CHEMICAL_PLANT.get(), CHEMICAL_PLANT_JEI, 4, 3,
            ChemicalPlantMenu.MENU_MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.chemicalPlant(recipe)), CHEMICAL_PLANT_JEI);
        registration.addRecipeTransferHandler(new MachineFillTransferHandler<>(
            registration.getTransferHelper(), AnvilMenu.class, ModMenus.ANVIL.get(),
            ANVIL_SMITHING_JEI, 0, 2, 3,
            (menu, recipe) -> MachineFillSpecs.anvilSmithing(recipe)), ANVIL_SMITHING_JEI);
        // Multi-module factories: a module locked to the recipe wins, otherwise the first empty
        // module is filled. Slot layout: 4 common slots, then each module's inputs.
        registration.addRecipeTransferHandler(new ModuleFillTransferHandler<>(
            registration.getTransferHelper(), AssemblyFactoryMenu.class,
            ModMenus.ASSEMBLY_FACTORY.get(), ASSEMBLY_JEI, 4,
            (menu, recipe) -> {
                for (int module = 0; module < 4; module++) {
                    boolean empty = true;
                    for (int i = 0; i < 12; i++) {
                        if (!menu.slots.get(5 + 14 * module + i).getItem().isEmpty()) {
                            empty = false;
                            break;
                        }
                    }
                    if (empty) return module;
                }
                return 0;
            },
            module -> new int[]{5 + 14 * module, 12}, AssemblyFactoryMenu.MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.assembly(recipe)), ASSEMBLY_JEI);
        registration.addRecipeTransferHandler(new ModuleFillTransferHandler<>(
            registration.getTransferHelper(), ChemicalFactoryMenu.class,
            ModMenus.CHEMICAL_FACTORY.get(), CHEMICAL_PLANT_JEI, 4,
            (menu, recipe) -> {
                for (int module = 0; module < 4; module++) {
                    if (recipe.getId().equals(menu.selection(module).recipeId())) return module;
                }
                for (int module = 0; module < 4; module++) {
                    boolean empty = true;
                    for (int i = 0; i < 3; i++) {
                        if (!menu.slots.get(5 + 7 * module + i).getItem().isEmpty()) {
                            empty = false;
                            break;
                        }
                    }
                    if (empty) return module;
                }
                return 0;
            },
            module -> new int[]{5 + 7 * module, 3}, ChemicalFactoryMenu.MENU_MACHINE_SLOTS,
            (menu, recipe) -> MachineFillSpecs.chemicalPlant(recipe)), CHEMICAL_PLANT_JEI);
    }

    /**
     * Basic JEI transfer info with a per-(menu, recipe) availability check. Used where a recipe is
     * only transferable under a condition the built-in square-slot handler cannot express (fluid
     * inputs, a stamp that must already be installed). Slot numbers are menu indices.
     */
    private static final class MachineTransferInfo<C extends AbstractContainerMenu, R>
            implements IRecipeTransferInfo<C, R> {
        private final Class<C> containerClass;
        private final MenuType<C> menuType;
        private final RecipeType<R> recipeType;
        private final int recipeSlotStart;
        private final int recipeSlotCount;
        private final int inventorySlotStart;
        private final int inventorySlotCount;
        private final BiPredicate<C, R> supported;

        private MachineTransferInfo(Class<C> containerClass, MenuType<C> menuType,
                                    RecipeType<R> recipeType, int recipeSlotStart,
                                    int recipeSlotCount, int inventorySlotStart,
                                    int inventorySlotCount, BiPredicate<C, R> supported) {
            this.containerClass = containerClass;
            this.menuType = menuType;
            this.recipeType = recipeType;
            this.recipeSlotStart = recipeSlotStart;
            this.recipeSlotCount = recipeSlotCount;
            this.inventorySlotStart = inventorySlotStart;
            this.inventorySlotCount = inventorySlotCount;
            this.supported = supported;
        }

        @Override
        public Class<? extends C> getContainerClass() {
            return containerClass;
        }

        @Override
        public Optional<MenuType<C>> getMenuType() {
            return Optional.of(menuType);
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return recipeType;
        }

        @Override
        public boolean canHandle(C container, R recipe) {
            return supported.test(container, recipe);
        }

        @Override
        public List<Slot> getRecipeSlots(C container, R recipe) {
            return container.slots.subList(recipeSlotStart, recipeSlotStart + recipeSlotCount);
        }

        @Override
        public List<Slot> getInventorySlots(C container, R recipe) {
            return container.slots.subList(inventorySlotStart,
                inventorySlotStart + inventorySlotCount);
        }
    }

    /**
     * Adds an ingredient with its required count. A count above 1 becomes a stack-size badge on
     * every alternative of a tag ingredient, so JEI shows "16" instead of a misleading "1".
     */
    private static void addCounted(IRecipeSlotBuilder builder, Ingredient ingredient, int count) {
        if (count <= 1) {
            builder.addIngredients(ingredient);
            return;
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : ingredient.getItems()) {
            stacks.add(stack.copyWithCount(count));
        }
        builder.addItemStacks(stacks);
    }

    private static FluidMachineCategory<CompressorRecipe> compressor(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_compressor").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            COMPRESSOR_JEI,
            Component.translatable("jei.hbm1201machine.compressor"),
            icon, icon,
            (builder, slot, recipe) -> {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                    .setBackground(slot, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                    .addIngredient(ForgeTypes.FLUID_STACK,
                        new FluidStack(recipe.inputFluid(), recipe.inputAmount()));
                builder.addSlot(RecipeIngredientRole.OUTPUT, 71, 9)
                    .setBackground(slot, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.outputAmount()), true, 16, 16)
                    .addIngredient(ForgeTypes.FLUID_STACK,
                        new FluidStack(recipe.outputFluid(), recipe.outputAmount()));
            },
            recipe -> Component.translatable("jei.hbm1201machine.compressor.info",
                recipe.inputPressure(), recipe.outputPressure())));
    }

    private static FluidMachineCategory<SolidificationRecipe> solidifier(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_solidifier").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            SOLIDIFIER_JEI,
            Component.translatable("jei.hbm1201machine.solidifier"),
            icon, icon,
            (builder, slot, recipe) -> {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                    .setBackground(slot, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                    .addIngredient(ForgeTypes.FLUID_STACK,
                        new FluidStack(recipe.inputFluid(), recipe.inputAmount()));
                builder.addSlot(RecipeIngredientRole.OUTPUT, 71, 9)
                    .setBackground(slot, -1, -1)
                    .addItemStack(recipe.result());
            },
            null));
    }

    private static FluidMachineCategory<CrystallizerRecipe> crystallizer(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_crystallizer").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            CRYSTALLIZER_JEI,
            Component.translatable("jei.hbm1201machine.crystallizer"),
            icon, icon,
            (builder, slot, recipe) -> {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                    .setBackground(slot, -1, -1)
                    .addIngredients(recipe.input());
                if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 21, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.fluidAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(FluidIds.byNameOrWaterWithNamespace(
                                recipe.fluidId(), "hbm1201resource"), recipe.fluidAmount()));
                }
                builder.addSlot(RecipeIngredientRole.OUTPUT, 71, 9)
                    .setBackground(slot, -1, -1)
                    .addItemStack(recipe.result());
            },
            recipe -> Component.translatable("jei.hbm1201machine.crystallizer.info",
                recipe.duration())));
    }

    private static FluidMachineCategory<VacuumDistillRecipe> vacuumDistill(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_vacuum_distill").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            VACUUM_DISTILL_JEI,
            Component.translatable("jei.hbm1201machine.vacuum_distill"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                List<FluidStack> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size(); i++) {
                    FluidStack output = outputs.get(i);
                    if (output.isEmpty()) continue;
                    int x = 25 + i * 22;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, x, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.vacuum_distill.info",
                recipe.inputAmount(), recipe.energy())));
    }

    private static FluidMachineCategory<FractionRecipe> fraction(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_fraction_tower").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            FRACTION_JEI,
            Component.translatable("jei.hbm1201machine.fraction"),
            icon, icon,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                List<FluidStack> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size(); i++) {
                    FluidStack output = outputs.get(i);
                    if (output.isEmpty()) continue;
                    int x = 45 + i * 22;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, x, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.fraction.info",
                recipe.inputAmount())));
    }

    private static FluidMachineCategory<RefineryRecipe> refinery(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_refinery").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            REFINERY_JEI,
            Component.translatable("jei.hbm1201machine.refinery"),
            icon, icon, 140, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                List<FluidStack> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size(); i++) {
                    FluidStack output = outputs.get(i);
                    if (output.isEmpty()) continue;
                    int x = 25 + i * 22;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, x, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output);
                }
                ItemStack solid = recipe.solid();
                if (solid != null && !solid.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 113, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(solid);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.refinery.info",
                recipe.inputAmount(), recipe.energy())));
    }

    private static FluidMachineCategory<CrackingRecipe> cracking(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_catalytic_cracker").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            CRACKING_JEI,
            Component.translatable("jei.hbm1201machine.cracking"),
            icon, icon, 100, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                if (recipe.steamAmount() > 0) {
                    Fluid steam = FluidIds.byNameOrWaterWithNamespace("steam", "hbm1201resource");
                    builder.addSlot(RecipeIngredientRole.INPUT, 23, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(recipe.steamAmount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(steam, recipe.steamAmount()));
                }
                FluidStack output1 = recipe.output1();
                if (!output1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 55, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output1.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output1);
                }
                FluidStack output2 = recipe.output2();
                if (!output2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 77, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output2.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output2);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.cracking.info",
                recipe.steamAmount())));
    }

    private static FluidMachineCategory<ReformingRecipe> reforming(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_catalytic_reformer").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            REFORMING_JEI,
            Component.translatable("jei.hbm1201machine.reforming"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                FluidStack[] outputs = {recipe.output1(), recipe.output2(), recipe.output3()};
                for (int i = 0; i < outputs.length; i++) {
                    FluidStack output = outputs[i];
                    if (output.isEmpty()) continue;
                    int x = 25 + i * 22;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, x, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.reforming.info",
                recipe.inputAmount())));
    }

    private static FluidMachineCategory<CokerRecipe> coker(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_coker").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            COKER_JEI,
            Component.translatable("jei.hbm1201machine.coker"),
            icon, icon, 90, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
                FluidStack byproduct = recipe.byproduct();
                if (byproduct != null && !byproduct.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 67, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, byproduct.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, byproduct);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.coker.info",
                recipe.inputAmount())));
    }

    private static FluidMachineCategory<HydrotreatingRecipe> hydrotreating(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_hydrotreater").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            HYDROTREATING_JEI,
            Component.translatable("jei.hbm1201machine.hydrotreating"),
            icon, icon, 100, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                if (recipe.hydrogenAmount() > 0) {
                    Fluid hydrogen = FluidIds.byNameOrWaterWithNamespace(
                        "hydrogen", "hbm1201resource");
                    builder.addSlot(RecipeIngredientRole.INPUT, 23, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(recipe.hydrogenAmount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(hydrogen, recipe.hydrogenAmount()));
                }
                FluidStack output1 = recipe.output1();
                if (!output1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 55, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output1.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output1);
                }
                FluidStack output2 = recipe.output2();
                if (!output2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 77, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output2.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output2);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.hydrotreating.info",
                recipe.hydrogenAmount(), recipe.hydrogenPressure())));
    }

    private static FluidMachineCategory<LiquefactionRecipe> liquefaction(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_liquefactor").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            LIQUEFACTION_JEI,
            Component.translatable("jei.hbm1201machine.liquefaction"),
            icon, icon,
            (builder, slot, recipe) -> {
                if (recipe.input().getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(recipe.input());
                }
                FluidStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.liquefaction.info",
                recipe.output().getAmount())));
    }

    private static FluidMachineCategory<ElectrolysisRecipe> electrolysis(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_electrolyser").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ELECTROLYSIS_JEI,
            Component.translatable("jei.hbm1201machine.electrolysis"),
            icon, icon, 140, 46,
            (builder, slot, recipe) -> {
                Fluid input = recipe.inputFluid();
                if (input != null && input != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.inputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(input, Math.max(1, recipe.inputAmount())));
                }
                FluidStack output1 = recipe.output1();
                if (!output1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 25, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output1.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output1);
                }
                FluidStack output2 = recipe.output2();
                if (!output2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 47, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, output2.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, output2);
                }
                List<ItemStack> byproducts = recipe.byproducts();
                if (byproducts != null) {
                    for (int i = 0; i < byproducts.size() && i < 3; i++) {
                        ItemStack byproduct = byproducts.get(i);
                        if (byproduct == null || byproduct.isEmpty()) continue;
                        builder.addSlot(RecipeIngredientRole.OUTPUT, 69 + i * 22, 9)
                            .setBackground(slot, -1, -1)
                            .addItemStack(byproduct);
                    }
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.electrolysis.info",
                recipe.duration())));
    }

    private static FluidMachineCategory<ElectrolyserMetalRecipe> electrolyserMetal(
            IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_electrolyser").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ELECTROLYSER_METAL_JEI,
            Component.translatable("jei.hbm1201machine.electrolyser_metal"),
            icon, icon, 160, 46,
            (builder, slot, recipe) -> {
                Item inputItem = ForgeRegistries.ITEMS.getValue(recipe.inputItem());
                if (inputItem != null && inputItem != Items.AIR) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(new ItemStack(inputItem));
                }
                ItemStack output1 = materialItem(recipe.output1());
                if (!output1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output1);
                }
                ItemStack output2 = materialItem(recipe.output2());
                if (!output2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 67, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output2);
                }
                List<ItemStack> byproducts = recipe.byproducts();
                if (byproducts != null) {
                    for (int i = 0; i < byproducts.size() && i < 3; i++) {
                        ItemStack byproduct = byproducts.get(i);
                        if (byproduct == null || byproduct.isEmpty()) continue;
                        builder.addSlot(RecipeIngredientRole.OUTPUT, 89 + i * 22, 9)
                            .setBackground(slot, -1, -1)
                            .addItemStack(byproduct);
                    }
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.electrolyser_metal.info",
                recipe.duration())));
    }

    private static FluidMachineCategory<MixerRecipe> mixer(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_mixer").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            MIXER_JEI,
            Component.translatable("jei.hbm1201machine.mixer"),
            icon, icon, 100, 46,
            (builder, slot, recipe) -> {
                FluidStack input1 = recipe.input1();
                if (input1 != null && !input1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, input1.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, input1);
                }
                FluidStack input2 = recipe.input2();
                if (input2 != null && !input2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 23, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, input2.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, input2);
                }
                Ingredient solid = recipe.solidInput();
                if (solid != null && solid.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(solid);
                }
                Fluid output = recipe.outputFluid();
                if (output != null && output != Fluids.EMPTY) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 69, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, recipe.outputAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(output, Math.max(1, recipe.outputAmount())));
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.mixer.info",
                recipe.duration())));
    }

    private static FluidMachineCategory<ChemicalPlantRecipe> chemicalPlant(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_chemical_plant").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            CHEMICAL_PLANT_JEI,
            Component.translatable("jei.hbm1201machine.chemical_plant"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<Ingredient> itemInputs = recipe.itemInputs();
                List<Integer> itemCounts = recipe.itemInputCounts();
                for (int i = 0; i < itemInputs.size() && i < 3; i++) {
                    Ingredient ingredient = itemInputs.get(i);
                    if (ingredient == null || ingredient.getItems().length == 0) continue;
                    int count = i < itemCounts.size() ? itemCounts.get(i) : 1;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1), ingredient, count);
                }
                List<FluidStack> fluidInputs = recipe.fluidInputs();
                for (int i = 0; i < fluidInputs.size() && i < 3; i++) {
                    FluidStack fluid = fluidInputs.get(i);
                    if (fluid == null || fluid.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluid.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluid);
                }
                List<ItemStack> itemOutputs = recipe.itemOutputs();
                for (int i = 0; i < itemOutputs.size() && i < 3; i++) {
                    ItemStack stack = itemOutputs.get(i);
                    if (stack == null || stack.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(stack);
                }
                List<FluidStack> fluidOutputs = recipe.fluidOutputs();
                for (int i = 0; i < fluidOutputs.size() && i < 3; i++) {
                    FluidStack fluid = fluidOutputs.get(i);
                    if (fluid == null || fluid.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluid.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluid);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.chemical_plant.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<ArcWelderRecipe> arcWelder(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_arc_welder").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ARC_WELDER_JEI,
            Component.translatable("jei.hbm1201machine.arc_welder"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                List<ArcWelderRecipe.IngredientSpec> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 3; i++) {
                    ArcWelderRecipe.IngredientSpec spec = inputs.get(i);
                    if (spec == null || spec.ingredient() == null) continue;
                    if (spec.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 9)
                        .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                }
                ArcWelderRecipe.FluidStackSpec fluid = recipe.fluid();
                if (fluid != null && fluid.fluid() != null && fluid.fluid() != Fluids.EMPTY
                    && fluid.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 67, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluid.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluid.fluid(), fluid.amount()));
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.arc_welder.info",
                recipe.duration(), recipe.consumption())));
    }

    private static FluidMachineCategory<SolderingRecipe> soldering(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_soldering_station").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            SOLDERING_JEI,
            Component.translatable("jei.hbm1201machine.soldering"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<SolderingRecipe.IngredientSpec> toppings = recipe.toppings();
                for (int i = 0; i < toppings.size() && i < 3; i++) {
                    SolderingRecipe.IngredientSpec spec = toppings.get(i);
                    if (spec == null || spec.ingredient() == null) continue;
                    if (spec.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                }
                List<SolderingRecipe.IngredientSpec> pcb = recipe.pcb();
                for (int i = 0; i < pcb.size() && i < 2; i++) {
                    SolderingRecipe.IngredientSpec spec = pcb.get(i);
                    if (spec == null || spec.ingredient() == null) continue;
                    if (spec.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 26)
                        .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                }
                List<SolderingRecipe.IngredientSpec> solder = recipe.solder();
                if (!solder.isEmpty()) {
                    SolderingRecipe.IngredientSpec spec = solder.get(0);
                    if (spec != null && spec.ingredient() != null
                        && spec.ingredient().getItems().length > 0) {
                        addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 45, 26)
                            .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                    }
                }
                SolderingRecipe.FluidSpec fluid = recipe.fluid();
                if (fluid != null && fluid.fluid() != null && fluid.fluid() != Fluids.EMPTY
                    && fluid.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 67, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluid.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluid.fluid(), fluid.amount()));
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 113, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.soldering.info",
                recipe.duration(), recipe.consumption())));
    }

    private static FluidMachineCategory<AssemblyRecipe> assembly(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_assembly_machine").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ASSEMBLY_JEI,
            Component.translatable("jei.hbm1201machine.assembly"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<AssemblyRecipe.IngredientSpec> inputs = recipe.inputs();
                // The machine has 12 input slots; recipes reach 10, so show all 12 (4 x 3 grid).
                for (int i = 0; i < inputs.size() && i < 12; i++) {
                    AssemblyRecipe.IngredientSpec spec = inputs.get(i);
                    if (spec == null || spec.ingredient() == null) continue;
                    if (spec.ingredient().getItems().length == 0) continue;
                    int x = 1 + (i % 4) * 22;
                    int y = 4 + (i / 4) * 18;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                        .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                }
                AssemblyRecipe.FluidSpec fluidInput = recipe.fluidInput();
                if (fluidInput != null && fluidInput.fluid() != null
                    && fluidInput.fluid() != Fluids.EMPTY && fluidInput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 89, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidInput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidInput.fluid(), fluidInput.amount()));
                }
                AssemblyRecipe.FluidSpec fluidOutput = recipe.fluidOutput();
                if (fluidOutput != null && fluidOutput.fluid() != null
                    && fluidOutput.fluid() != Fluids.EMPTY && fluidOutput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 111, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidOutput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidOutput.fluid(), fluidOutput.amount()));
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 133, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.assembly.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<PrecAssRecipe> precass(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_precass").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            PRECASS_JEI,
            Component.translatable("jei.hbm1201machine.precass"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<PrecAssRecipe.IngredientSpec> inputs = recipe.inputs();
                // The machine has a 3x3 input grid; recipes reach 6, so show up to 9 in a 3x3 grid.
                for (int i = 0; i < inputs.size() && i < 9; i++) {
                    PrecAssRecipe.IngredientSpec spec = inputs.get(i);
                    if (spec == null || spec.ingredient() == null) continue;
                    if (spec.ingredient().getItems().length == 0) continue;
                    int x = 1 + (i % 3) * 22;
                    int y = 4 + (i / 3) * 18;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                        .setBackground(slot, -1, -1), spec.ingredient(), spec.count());
                }
                PrecAssRecipe.FluidSpec fluidInput = recipe.fluidInput();
                if (fluidInput != null && fluidInput.fluid() != null
                    && fluidInput.fluid() != Fluids.EMPTY && fluidInput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 67, 4)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidInput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidInput.fluid(), fluidInput.amount()));
                }
                PrecAssRecipe.FluidSpec fluidOutput = recipe.fluidOutput();
                if (fluidOutput != null && fluidOutput.fluid() != null
                    && fluidOutput.fluid() != Fluids.EMPTY && fluidOutput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 67, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidOutput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidOutput.fluid(), fluidOutput.amount()));
                }
                List<ItemStack> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size() && i < 2; i++) {
                    ItemStack stack = outputs.get(i);
                    if (stack == null || stack.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(stack);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.precass.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<BlastFurnaceRecipe> blastFurnace(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_blast_furnace").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            BLAST_FURNACE_JEI,
            Component.translatable("jei.hbm1201machine.blast_furnace"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                List<Ingredient> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 3; i++) {
                    Ingredient ingredient = inputs.get(i);
                    if (ingredient == null || ingredient.getItems().length == 0) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(ingredient);
                }
                ItemStack output = recipe.result();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            null));
    }

    private static FluidMachineCategory<BreederRecipe> breeder(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_reactor_breeding").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            BREEDER_JEI,
            Component.translatable("jei.hbm1201machine.breeder"),
            icon, icon,
            (builder, slot, recipe) -> {
                Ingredient input = recipe.input();
                if (input != null && input.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input);
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.breeder.info",
                recipe.flux())));
    }

    private static FluidMachineCategory<CentrifugeRecipe> centrifuge(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_centrifuge").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            CENTRIFUGE_JEI,
            Component.translatable("jei.hbm1201machine.centrifuge"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                Ingredient input = recipe.input();
                if (input != null && input.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input);
                }
                for (int i = 0; i < recipe.resultCount() && i < 4; i++) {
                    ItemStack result = recipe.result(i);
                    if (result.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 25 + i * 22, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(result);
                }
            },
            null));
    }

    private static FluidMachineCategory<GasCentrifugeRecipe> gasCentrifuge(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_gascent").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            GAS_CENTRIFUGE_JEI,
            Component.translatable("jei.hbm1201machine.gas_centrifuge"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                String stage = recipe.stage();
                if ("uf6".equals(stage) || "puf6".equals(stage)) {
                    Fluid input = FluidIds.byNameOrWaterWithNamespace(stage, "hbm1201resource");
                    if (input != null && input != Fluids.EMPTY && recipe.consumed() > 0) {
                        builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                            .setBackground(slot, -1, -1)
                            .setFluidRenderer(recipe.consumed(), true, 16, 16)
                            .addIngredient(ForgeTypes.FLUID_STACK,
                                new FluidStack(input, recipe.consumed()));
                    }
                }
                for (int i = 0; i < recipe.resultCount() && i < 3; i++) {
                    ItemStack result = recipe.result(i);
                    if (result.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45 + i * 22, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(result);
                }
            },
            recipe -> {
                if (recipe.highSpeed()) {
                    return Component.translatable("jei.hbm1201machine.gas_centrifuge.info.fast",
                        recipe.stage(), recipe.consumed());
                }
                return Component.translatable("jei.hbm1201machine.gas_centrifuge.info",
                    recipe.stage(), recipe.consumed());
            }));
    }

    private static FluidMachineCategory<RockMillRecipe> rockMill(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_rockmill").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ROCK_MILL_JEI,
            Component.translatable("jei.hbm1201machine.rock_mill"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<Ingredient> itemInputs = recipe.itemInputs();
                for (int i = 0; i < itemInputs.size() && i < 3; i++) {
                    Ingredient ingredient = itemInputs.get(i);
                    if (ingredient == null || ingredient.getItems().length == 0) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addIngredients(ingredient);
                }
                FluidStack fluidInput = recipe.fluidInput();
                if (fluidInput != null && !fluidInput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluidInput.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluidInput);
                }
                FluidStack fluidOutput = recipe.fluidOutput();
                if (fluidOutput != null && !fluidOutput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 23, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluidOutput.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluidOutput);
                }
                List<ItemStack> itemOutputs = recipe.itemOutputs();
                for (int i = 0; i < itemOutputs.size() && i < 3; i++) {
                    ItemStack stack = itemOutputs.get(i);
                    if (stack == null || stack.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(stack);
                }
                List<RockMillRecipe.ChanceOutput> chanceOutputs = recipe.chanceOutputs();
                int totalWeight = 0;
                for (RockMillRecipe.ChanceOutput chance : chanceOutputs) {
                    if (chance != null) totalWeight += chance.weight();
                }
                final int total = totalWeight;
                for (int i = 0; i < chanceOutputs.size() && i < 3; i++) {
                    RockMillRecipe.ChanceOutput chance = chanceOutputs.get(i);
                    if (chance == null || chance.stack() == null || chance.stack().isEmpty()) continue;
                    final int percent = chancePercent(chance.weight(), total);
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .addItemStack(chance.stack())
                        .addTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.hbm1201machine.chance", percent)));
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.rock_mill.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<SupercomputerRecipe> supercomputer(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_supercomputer").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            SUPERCOMPUTER_JEI,
            Component.translatable("jei.hbm1201machine.supercomputer"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<Ingredient> itemInputs = recipe.itemInputs();
                for (int i = 0; i < itemInputs.size() && i < 3; i++) {
                    Ingredient ingredient = itemInputs.get(i);
                    if (ingredient == null || ingredient.getItems().length == 0) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addIngredients(ingredient);
                }
                FluidStack fluidInput = recipe.fluidInput();
                if (fluidInput != null && !fluidInput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluidInput.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluidInput);
                }
                FluidStack fluidOutput = recipe.fluidOutput();
                if (fluidOutput != null && !fluidOutput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 23, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluidOutput.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluidOutput);
                }
                List<ItemStack> itemOutputs = recipe.itemOutputs();
                for (int i = 0; i < itemOutputs.size() && i < 3; i++) {
                    ItemStack stack = itemOutputs.get(i);
                    if (stack == null || stack.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(stack);
                }
                List<SupercomputerRecipe.ChanceOutput> chanceOutputs = recipe.chanceOutputs();
                int totalWeight = 0;
                for (SupercomputerRecipe.ChanceOutput chance : chanceOutputs) {
                    if (chance != null) totalWeight += chance.weight();
                }
                final int total = totalWeight;
                for (int i = 0; i < chanceOutputs.size() && i < 3; i++) {
                    SupercomputerRecipe.ChanceOutput chance = chanceOutputs.get(i);
                    if (chance == null || chance.stack() == null || chance.stack().isEmpty()) continue;
                    final int percent = chancePercent(chance.weight(), total);
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .addItemStack(chance.stack())
                        .addTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.hbm1201machine.chance", percent)));
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.supercomputer.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<PyroOvenRecipe> pyroOven(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_pyrooven").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            PYROOVEN_JEI,
            Component.translatable("jei.hbm1201machine.pyrooven"),
            icon, icon, 120, 60,
            (builder, slot, recipe) -> {
                PyroOvenRecipe.IngredientSpec itemInput = recipe.inputItem();
                if (itemInput != null && itemInput.ingredient() != null
                    && itemInput.ingredient().getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 4)
                        .setBackground(slot, -1, -1)
                        .addIngredients(itemInput.ingredient());
                }
                PyroOvenRecipe.FluidSpec fluidInput = recipe.inputFluid();
                if (fluidInput != null && fluidInput.fluid() != null
                    && fluidInput.fluid() != Fluids.EMPTY && fluidInput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidInput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidInput.fluid(), fluidInput.amount()));
                }
                ItemStack itemOutput = recipe.outputItem();
                if (itemOutput != null && !itemOutput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(itemOutput);
                }
                PyroOvenRecipe.FluidSpec fluidOutput = recipe.outputFluid();
                if (fluidOutput != null && fluidOutput.fluid() != null
                    && fluidOutput.fluid() != Fluids.EMPTY && fluidOutput.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluidOutput.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluidOutput.fluid(), fluidOutput.amount()));
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.pyrooven.info",
                recipe.duration())));
    }

    private static FluidMachineCategory<CombinationRecipe> combination(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("furnace_combination").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            COMBINATION_JEI,
            Component.translatable("jei.hbm1201machine.combination"),
            icon, icon,
            (builder, slot, recipe) -> {
                Ingredient input = recipe.input();
                if (input != null && input.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input);
                }
                ItemStack output = recipe.output();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 45, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
                CombinationRecipe.FluidSpec fluid = recipe.fluid();
                if (fluid != null && fluid.fluid() != null && fluid.fluid() != Fluids.EMPTY
                    && fluid.amount() > 0) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 67, 9)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(fluid.amount(), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK,
                            new FluidStack(fluid.fluid(), fluid.amount()));
                }
            },
            null));
    }

    private static FluidMachineCategory<RotaryFurnaceRecipe> rotaryFurnace(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_rotary_furnace").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ROTARY_FURNACE_JEI,
            Component.translatable("jei.hbm1201machine.rotary_furnace"),
            icon, icon, 120, 60,
            (builder, slot, recipe) -> {
                List<RotaryFurnaceRecipe.Input> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 3; i++) {
                    RotaryFurnaceRecipe.Input input = inputs.get(i);
                    if (input == null || input.ingredient() == null) continue;
                    if (input.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1), input.ingredient(), input.count());
                }
                if (!recipe.fluidId().isEmpty() && recipe.fluidAmount() > 0) {
                    Fluid fluid = FluidIds.byNameOrWaterWithNamespace(
                        recipe.fluidId(), "hbm1201resource");
                    if (fluid != null && fluid != Fluids.EMPTY) {
                        builder.addSlot(RecipeIngredientRole.INPUT, 1, 26)
                            .setBackground(slot, -1, -1)
                            .setFluidRenderer(recipe.fluidAmount(), true, 16, 16)
                            .addIngredient(ForgeTypes.FLUID_STACK,
                                new FluidStack(fluid, recipe.fluidAmount()));
                    }
                }
                int ingots = Math.max(1, recipe.outputAmount() / MaterialShape.INGOT.quanta());
                ItemStack output = MaterialItems.itemFor(
                    recipe.outputMaterial(), MaterialShape.INGOT, ingots);
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.rotary_furnace.info",
                recipe.steam())));
    }

    private static FluidMachineCategory<SilexRecipe> silex(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_silex").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            SILEX_JEI,
            Component.translatable("jei.hbm1201machine.silex"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                Ingredient input = recipe.input();
                if (input != null && input.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 4)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input);
                }
                if (!recipe.fluidInput().isEmpty() && recipe.fluidConsumed() > 0) {
                    Fluid fluid = FluidIds.byNameOrWaterWithNamespace(
                        recipe.fluidInput(), "hbm1201resource");
                    if (fluid != null && fluid != Fluids.EMPTY) {
                        builder.addSlot(RecipeIngredientRole.INPUT, 1, 26)
                            .setBackground(slot, -1, -1)
                            .setFluidRenderer(recipe.fluidConsumed(), true, 16, 16)
                            .addIngredient(ForgeTypes.FLUID_STACK,
                                new FluidStack(fluid, recipe.fluidConsumed()));
                    }
                }
                List<SilexRecipe.Output> outputs = recipe.outputs();
                final int total = recipe.totalWeight();
                for (int i = 0; i < outputs.size() && i < 3; i++) {
                    SilexRecipe.Output output = outputs.get(i);
                    if (output == null || output.stack() == null || output.stack().isEmpty()) continue;
                    final int percent = chancePercent(output.weight(), total);
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output.stack())
                        .addTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.hbm1201machine.chance", percent)));
                }
            },
            recipe -> recipe.pelletStage() >= 0
                ? Component.translatable("jei.hbm1201machine.silex.info_pellet",
                    recipe.laser().display(), recipe.fluidConsumed(),
                    pelletStageName(recipe.pelletStage()))
                : Component.translatable("jei.hbm1201machine.silex.info",
                    recipe.laser().display(), recipe.fluidConsumed())));
    }

    /** 1091: stage label for SILEX pellet rows (same wording as the pellet item tooltip). */
    private static Component pelletStageName(int stage) {
        String key = switch (stage % 5) {
            case 0 -> "trait.rbmk.pellet.brandNew";
            case 1 -> "trait.rbmk.pellet.barelyDepleted";
            case 2 -> "trait.rbmk.pellet.moderatelyDepleted";
            case 3 -> "trait.rbmk.pellet.highlyDepleted";
            default -> "trait.rbmk.pellet.fullyDepleted";
        };
        Component base = Component.translatable(key);
        if (stage >= 5) {
            return base.copy().append(" + ")
                .append(Component.translatable("trait.rbmk.pellet.xenon"));
        }
        return base;
    }

    private static int chancePercent(int weight, int total) {
        if (total <= 0) return 0;
        return Math.max(1, Math.round(weight * 100f / total));
    }

    /** Molten material -> representative ingot stack (approximate: quanta / 72, min 1). */
    private static ItemStack materialItem(MaterialStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        int count = Math.max(1, (stack.amount() + MaterialShape.INGOT.quanta() - 1)
            / MaterialShape.INGOT.quanta());
        ItemStack item = MaterialItems.itemFor(stack.material(), MaterialShape.INGOT, count);
        return item == null ? ItemStack.EMPTY : item;
    }

    private static FluidMachineCategory<CrucibleRecipe> crucible(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_crucible").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            CRUCIBLE_JEI,
            Component.translatable("jei.hbm1201machine.crucible"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<MaterialStack> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 3; i++) {
                    ItemStack input = materialItem(inputs.get(i));
                    if (input.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(input);
                }
                List<MaterialStack> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size() && i < 3; i++) {
                    ItemStack output = materialItem(outputs.get(i));
                    if (output.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.crucible.info",
                recipe.frequency())));
    }

    private static FluidMachineCategory<PurexRecipe> purex(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("machine_purex").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            PUREX_JEI,
            Component.translatable("jei.hbm1201machine.purex"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<Ingredient> itemInputs = recipe.itemInputs();
                for (int i = 0; i < itemInputs.size() && i < 3; i++) {
                    Ingredient ingredient = itemInputs.get(i);
                    if (ingredient == null || ingredient.getItems().length == 0) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addIngredients(ingredient);
                }
                List<FluidStack> fluidInputs = recipe.fluidInputs();
                for (int i = 0; i < fluidInputs.size() && i < 3; i++) {
                    FluidStack fluid = fluidInputs.get(i);
                    if (fluid == null || fluid.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluid.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluid);
                }
                List<ItemStack> itemOutputs = recipe.itemOutputs();
                for (int i = 0; i < itemOutputs.size() && i < 3; i++) {
                    ItemStack stack = itemOutputs.get(i);
                    if (stack == null || stack.isEmpty()) continue;
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91 + i * 22, 4)
                        .setBackground(slot, -1, -1)
                        .addItemStack(stack);
                }
                FluidStack fluidOutput = recipe.fluidOutput();
                if (fluidOutput != null && !fluidOutput.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 26)
                        .setBackground(slot, -1, -1)
                        .setFluidRenderer(Math.max(1, fluidOutput.getAmount()), true, 16, 16)
                        .addIngredient(ForgeTypes.FLUID_STACK, fluidOutput);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.purex.info",
                recipe.duration(), recipe.power())));
    }

    private static FluidMachineCategory<ParticleAcceleratorRecipe> particleAccelerator(
            IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.PA_SOURCE.get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            PARTICLE_ACCELERATOR_JEI,
            Component.translatable("jei.hbm1201machine.particle_accelerator"),
            icon, icon, 120, 46,
            (builder, slot, recipe) -> {
                Ingredient input1 = recipe.input1();
                if (input1 != null && input1.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input1);
                }
                Ingredient input2 = recipe.input2();
                if (input2 != null && input2.getItems().length > 0) {
                    builder.addSlot(RecipeIngredientRole.INPUT, 23, 9)
                        .setBackground(slot, -1, -1)
                        .addIngredients(input2);
                }
                ItemStack output1 = recipe.output1();
                if (output1 != null && !output1.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 55, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output1);
                }
                ItemStack output2 = recipe.output2();
                if (output2 != null && !output2.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 77, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output2);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.particle_accelerator.info",
                recipe.momentum())));
    }

    private static FluidMachineCategory<AnvilSmithingRecipe> anvilSmithing(IGuiHelper helper) {
        ItemStack icon = new ItemStack(
            org.ffp.hbm1201nuclear.common.init.ModBlocks.ANVILS.get("iron").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ANVIL_SMITHING_JEI,
            Component.translatable("jei.hbm1201machine.anvil_smithing"),
            icon, icon,
            (builder, slot, recipe) -> {
                List<AnvilSmithingRecipe.Input> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 2; i++) {
                    AnvilSmithingRecipe.Input input = inputs.get(i);
                    if (input == null || input.ingredient() == null) continue;
                    if (input.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 9)
                        .setBackground(slot, -1, -1), input.ingredient(), input.count());
                }
                ItemStack output = recipe.result();
                if (output != null && !output.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 55, 9)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output);
                }
            },
            recipe -> Component.translatable("jei.hbm1201machine.anvil_smithing.info",
                recipe.tier())));
    }

    private static FluidMachineCategory<AnvilConstructionRecipe> anvilConstruction(
            IGuiHelper helper) {
        ItemStack icon = new ItemStack(
            org.ffp.hbm1201nuclear.common.init.ModBlocks.ANVILS.get("iron").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            ANVIL_CONSTRUCTION_JEI,
            Component.translatable("jei.hbm1201machine.anvil_construction"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                List<AnvilConstructionRecipe.Input> inputs = recipe.inputs();
                for (int i = 0; i < inputs.size() && i < 5; i++) {
                    AnvilConstructionRecipe.Input input = inputs.get(i);
                    if (input == null || input.ingredient() == null) continue;
                    if (input.ingredient().getItems().length == 0) continue;
                    addCounted(builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 22, 4)
                        .setBackground(slot, -1, -1), input.ingredient(), input.count());
                }
                List<AnvilConstructionRecipe.Output> outputs = recipe.outputs();
                for (int i = 0; i < outputs.size() && i < 3; i++) {
                    AnvilConstructionRecipe.Output output = outputs.get(i);
                    if (output == null || output.stack() == null
                        || output.stack().isEmpty()) {
                        continue;
                    }
                    final int percent = Math.round(output.chance() * 100.0F);
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 1 + i * 22, 26)
                        .setBackground(slot, -1, -1)
                        .addItemStack(output.stack())
                        .addTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.hbm1201machine.chance", percent)));
                }
            },
            HbmJeiPlugin::anvilTierText));
    }

    private static Component anvilTierText(AnvilConstructionRecipe recipe) {
        if (recipe.tierUpper() < 0) {
            return Component.translatable(
                "jei.hbm1201machine.anvil_construction.tier", recipe.tierLower());
        }
        return Component.translatable(
            "jei.hbm1201machine.anvil_construction.tier_range",
            recipe.tierLower(), recipe.tierUpper());
    }

    private static ItemMachineCategory<CrushingRecipe> crushing(IGuiHelper helper) {
        return new ItemMachineCategory<>(helper, new ItemMachineCategory.Spec<>(
            CRUSHING_JEI,
            Component.translatable("jei.hbm1201machine.crushing"),
            new ItemStack(ModBlocks.CRUSHER.get()),
            new ItemStack(ModBlocks.CRUSHER.get()),
            CrushingRecipe::ingredient,
            recipe -> recipe.getResultItem(Minecraft.getInstance().level.registryAccess()),
            recipe -> Component.translatable("jei.hbm1201machine.crushing.info",
                recipe.energy(), recipe.processingTime())));
    }

    private static ItemMachineCategory<PressRecipe> press(IGuiHelper helper) {
        return new ItemMachineCategory<>(helper, new ItemMachineCategory.Spec<>(
            PRESS_JEI,
            Component.translatable("jei.hbm1201machine.press"),
            new ItemStack(ModBlocks.MACHINES.get("machine_press").get()),
            new ItemStack(ModBlocks.MACHINES.get("machine_press").get()),
            PressRecipe::input,
            recipe -> recipe.getResultItem(Minecraft.getInstance().level.registryAccess()),
            recipe -> Component.translatable("jei.hbm1201machine.press.info",
                recipe.stamp().name())));
    }

    private static ItemMachineCategory<ShredderRecipe> shredder(IGuiHelper helper) {
        return new ItemMachineCategory<>(helper, new ItemMachineCategory.Spec<>(
            SHREDDER_JEI,
            Component.translatable("jei.hbm1201machine.shredder"),
            new ItemStack(ModBlocks.MACHINES.get("machine_shredder").get()),
            new ItemStack(ModBlocks.MACHINES.get("machine_shredder").get()),
            ShredderRecipe::ingredient,
            ShredderRecipe::result,
            null));
    }

    private static ItemMachineCategory<RbmkDisassemblyRecipe> rbmkDisassembly(IGuiHelper helper) {
        ItemStack icon = new ItemStack(org.ffp.hbm1201machine.common.init.ModItems.RBMK_FUEL_EMPTY.get());
        return new ItemMachineCategory<>(helper, new ItemMachineCategory.Spec<>(
            RBMK_DISASSEMBLY_JEI,
            Component.translatable("jei.hbm1201machine.rbmk_disassembly"),
            icon,
            new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE),
            recipe -> recipe.getIngredients().get(0),
            RbmkDisassemblyRecipe::displayResult,
            recipe -> Component.translatable("jei.hbm1201machine.rbmk_disassembly.info")));
    }

    /**
     * 1099: foundry casting. Input slots show the mold and a representative item of the molten
     * material; the footer/tooltip states the real foundry cost in material quanta (1 ingot = 72).
     */
    private static FluidMachineCategory<FoundryCastListing.Entry> foundryCast(IGuiHelper helper) {
        ItemStack icon = new ItemStack(ModBlocks.MACHINES.get("foundry_basin").get());
        return new FluidMachineCategory<>(helper, new FluidMachineCategory.Spec<>(
            FOUNDRY_CAST_JEI,
            Component.translatable("jei.hbm1201machine.foundry_cast"),
            icon, icon, 160, 60,
            (builder, slot, recipe) -> {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
                    .setBackground(slot, -1, -1)
                    .addItemStack(recipe.moldStack());
                builder.addSlot(RecipeIngredientRole.INPUT, 23, 9)
                    .setBackground(slot, -1, -1)
                    .addItemStack(recipe.materialStack())
                    .addTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.hbm1201machine.foundry_cast.molten",
                            recipe.cost())));
                builder.addSlot(RecipeIngredientRole.OUTPUT, 111, 9)
                    .setBackground(slot, -1, -1)
                    .addItemStack(recipe.output());
            },
            recipe -> Component.translatable("jei.hbm1201machine.foundry_cast.info",
                recipe.cost(), Component.translatable(recipe.large()
                    ? "jei.hbm1201machine.foundry_cast.large"
                    : "jei.hbm1201machine.foundry_cast.small"))));
    }
}
