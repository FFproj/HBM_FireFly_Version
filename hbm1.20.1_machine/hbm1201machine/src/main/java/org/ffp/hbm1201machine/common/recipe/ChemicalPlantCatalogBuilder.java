package org.ffp.hbm1201machine.common.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.api.recipe.OutputHint;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeChoice;

import java.util.ArrayList;
import java.util.List;

/** Turns server-side chemical plant recipes into the client-facing selection catalog. */
public final class ChemicalPlantCatalogBuilder {

    private ChemicalPlantCatalogBuilder() {}

    public static RecipeCatalog build(List<ChemicalPlantRecipe> recipes, int revision) {
        List<RecipeChoice> choices = new ArrayList<>(recipes.size());
        for (ChemicalPlantRecipe recipe : recipes) choices.add(choice(recipe));
        return new RecipeCatalog(revision, choices);
    }

    private static RecipeChoice choice(ChemicalPlantRecipe recipe) {
        List<OutputHint> outputs = new ArrayList<>(6);
        for (ItemStack stack : recipe.itemOutputs()) {
            if (!stack.isEmpty()) outputs.add(OutputHint.item(stack));
        }
        for (FluidStack stack : recipe.fluidOutputs()) {
            if (!stack.isEmpty()) outputs.add(OutputHint.fluid(stack));
        }

        List<String> inputLines = new ArrayList<>(6);
        StringBuilder search = new StringBuilder(recipe.getId().toString()).append(' ');
        for (int i = 0; i < recipe.itemInputs().size(); i++) {
            int count = recipe.itemInputCounts().get(i);
            String name = firstItemName(recipe.itemInputs().get(i).getItems());
            String line = clip(count + "x " + name, 200);
            inputLines.add(line);
            search.append(line).append(' ');
        }
        for (FluidStack stack : recipe.fluidInputs()) {
            String name = new FluidStack(stack.getFluid(), 1).getDisplayName().getString();
            String line = clip(stack.getAmount() + " mB " + name, 200);
            inputLines.add(line);
            search.append(line).append(' ');
        }

        String label = outputName(outputs);
        if (label.isEmpty()) label = firstLine(inputLines);
        if (label.isEmpty()) label = recipe.getId().getPath();
        for (OutputHint hint : outputs) {
            String name = hintName(hint);
            if (!name.isEmpty()) search.append(name).append(' ');
        }
        search.append(recipe.getId().getPath());
        return new RecipeChoice(recipe.getId(), clip(label, 200), clip(search.toString(), 500),
            outputs, inputLines, recipe.duration(), recipe.power());
    }

    private static String outputName(List<OutputHint> outputs) {
        if (outputs.isEmpty()) return "";
        return hintName(outputs.get(0));
    }

    private static String hintName(OutputHint hint) {
        if (hint.item() != null) return hint.item().getHoverName().getString();
        if (hint.fluid() != null) return hint.fluid().getDisplayName().getString();
        return "";
    }

    private static String firstItemName(ItemStack[] items) {
        if (items == null || items.length == 0) return "unknown";
        return items[0].getHoverName().getString();
    }

    private static String firstLine(List<String> lines) {
        return lines.isEmpty() ? "" : lines.get(0);
    }

    private static String clip(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
