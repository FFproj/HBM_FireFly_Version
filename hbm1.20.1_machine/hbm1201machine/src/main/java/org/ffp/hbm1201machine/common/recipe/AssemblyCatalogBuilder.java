package org.ffp.hbm1201machine.common.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.recipe.OutputHint;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeChoice;

import java.util.ArrayList;
import java.util.List;

/** Turns server-side assembly recipes into the reusable client recipe-selection catalog. */
public final class AssemblyCatalogBuilder {

    private AssemblyCatalogBuilder() {}

    public static RecipeCatalog build(List<AssemblyRecipe> recipes, int revision) {
        List<RecipeChoice> choices = new ArrayList<>(recipes.size());
        for (AssemblyRecipe recipe : recipes) choices.add(choice(recipe));
        return new RecipeCatalog(revision, choices);
    }

    private static RecipeChoice choice(AssemblyRecipe recipe) {
        List<OutputHint> outputs = new ArrayList<>(2);
        if (!recipe.output().isEmpty()) outputs.add(OutputHint.item(recipe.output()));
        if (recipe.fluidOutput() != null) {
            outputs.add(OutputHint.fluid(new FluidStack(recipe.fluidOutput().fluid(),
                recipe.fluidOutput().amount())));
        }

        List<String> inputLines = new ArrayList<>(6);
        StringBuilder search = new StringBuilder(recipe.getId().toString()).append(' ');
        for (AssemblyRecipe.IngredientSpec spec : recipe.inputs()) {
            String name = ingredientName(spec.ingredient());
            String line = clip(spec.count() + "x " + name, 200);
            inputLines.add(line);
            search.append(line).append(' ');
        }
        if (recipe.fluidInput() != null) {
            String name = new FluidStack(recipe.fluidInput().fluid(), 1).getDisplayName().getString();
            String line = clip(recipe.fluidInput().amount() + " mB " + name, 200);
            inputLines.add(line);
            search.append(line).append(' ');
        }

        String label = outputs.isEmpty() ? "" : hintName(outputs.get(0));
        if (label.isEmpty()) label = inputLines.isEmpty() ? recipe.getId().getPath() : inputLines.get(0);
        for (OutputHint hint : outputs) search.append(' ').append(hintName(hint));
        search.append(' ').append(recipe.getId().getPath());
        return new RecipeChoice(recipe.getId(), clip(label, 200), clip(search.toString(), 500),
            outputs, inputLines, recipe.duration(), recipe.power());
    }

    private static String ingredientName(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? "unknown" : items[0].getHoverName().getString();
    }

    private static String hintName(OutputHint hint) {
        if (hint.item() != null) return hint.item().getHoverName().getString();
        if (hint.fluid() != null) return hint.fluid().getDisplayName().getString();
        return "";
    }

    private static String clip(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
