package org.ffp.hbmaddontemplate;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;
import com.fireflytech.core.common.datagen.MachineRecipeProvider;

import java.util.function.Consumer;

/**
 * Reference recipe datagen for the Machine Kit template (分析/241 P5 收尾). Recipes reference the
 * kit's generated items through {@link com.fireflytech.core.api.machine.MachineHandle#item()}, so
 * the ids can never drift from the registered machines.
 */
public final class AddonRecipeProvider extends MachineRecipeProvider {

    public AddonRecipeProvider(PackOutput output) {
        super(output, AddonTemplate.MODID);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> writer) {
        saveOut(writer, id("demo_machine"),
            shaped(RecipeCategory.MISC, AddonTemplate.DEMO_MACHINE.item().get(), 1,
                "III", "ICI", "III")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT),
            Items.IRON_INGOT);

        saveOut(writer, id("demo_processing_machine"),
            shaped(RecipeCategory.MISC, AddonTemplate.DEMO_PROCESSING.item().get(), 1,
                "IRI", "RFR", "IRI")
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('F', Items.FURNACE),
            Items.REDSTONE);
    }
}
