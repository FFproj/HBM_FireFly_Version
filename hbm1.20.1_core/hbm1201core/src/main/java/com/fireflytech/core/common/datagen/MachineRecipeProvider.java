package com.fireflytech.core.common.datagen;

import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import java.util.function.Consumer;

/**
 * Recipe datagen base for Machine Kit addons (分析/241 P5 收尾). Extends the vanilla
 * {@link RecipeProvider} (recipe JSON plus unlock advancements) and adds the two conveniences kit
 * addons need:
 *
 * <ul>
 *   <li>{@link #id(String)} prefixes paths with the addon's modid, matching the kit's machine ids;</li>
 *   <li>{@link #saveOut} always adds an {@code unlockedBy} criterion, which vanilla's builders
 *   require, using a caller-supplied unlock item.</li>
 * </ul>
 *
 * <p>Typical addon provider:
 * <pre>{@code
 * public final class AddonRecipeProvider extends MachineRecipeProvider {
 *     public AddonRecipeProvider(PackOutput output) { super(output, MODID); }
 *
 *     @Override
 *     protected void buildRecipes(Consumer<FinishedRecipe> writer) {
 *         saveOut(writer, id("demo_processing_machine"), shaped(RecipeCategory.MISC,
 *             AddonTemplate.DEMO_PROCESSING.item().get(), 1, "IRI", "RFR", "IRI")
 *             .define('I', Items.IRON_INGOT)
 *             .define('R', Items.REDSTONE)
 *             .define('F', Items.FURNACE), Items.REDSTONE);
 *     }
 * }
 * }</pre>
 *
 * <p>Register it from {@code GatherDataEvent} with {@code event.includeServer()}.
 */
public abstract class MachineRecipeProvider extends RecipeProvider {

    private final String modid;

    protected MachineRecipeProvider(PackOutput output, String modid) {
        super(output);
        this.modid = modid;
    }

    /** {@code modid:path} for a recipe id. */
    protected ResourceLocation id(String path) {
        return new ResourceLocation(modid, path);
    }

    /** Shaped builder with the pattern rows applied; caller adds {@code define} entries. */
    protected static ShapedRecipeBuilder shaped(RecipeCategory category, ItemLike result, int count,
                                                String... pattern) {
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(category, result, count);
        for (String row : pattern) builder.pattern(row);
        return builder;
    }

    /** Shapeless builder; caller adds {@code requires} entries. */
    protected static ShapelessRecipeBuilder shapeless(RecipeCategory category, ItemLike result,
                                                      int count) {
        return ShapelessRecipeBuilder.shapeless(category, result, count);
    }

    /** Writes a shaped recipe with the mandatory unlock criterion. */
    protected static void saveOut(Consumer<FinishedRecipe> writer, ResourceLocation id,
                                  ShapedRecipeBuilder builder, ItemLike unlock) {
        builder.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(unlock));
        builder.save(writer, id);
    }

    /** Writes a shapeless recipe with the mandatory unlock criterion. */
    protected static void saveOut(Consumer<FinishedRecipe> writer, ResourceLocation id,
                                  ShapelessRecipeBuilder builder, ItemLike unlock) {
        builder.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(unlock));
        builder.save(writer, id);
    }
}
