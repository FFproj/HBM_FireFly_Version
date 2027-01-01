package org.ffp.hbm1201machine.common.recipe;

import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import com.fireflytech.core.api.recipe.OutputHint;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeChoice;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.ScrapItem;

import java.util.ArrayList;
import java.util.List;

/** Turns server-side crucible alloy recipes into the shared searchable selection catalog. */
public final class CrucibleCatalogBuilder {

    private CrucibleCatalogBuilder() {}

    public static RecipeCatalog build(List<CrucibleRecipe> recipes, int revision) {
        List<RecipeChoice> choices = new ArrayList<>(recipes.size());
        for (CrucibleRecipe recipe : recipes) choices.add(choice(recipe));
        return new RecipeCatalog(revision, choices);
    }

    private static RecipeChoice choice(CrucibleRecipe recipe) {
        List<OutputHint> outputs = new ArrayList<>(recipe.outputs().size());
        StringBuilder search = new StringBuilder(recipe.getId().toString()).append(' ');
        if (recipe.name() != null) search.append(recipe.name()).append(' ');

        for (MaterialStack output : recipe.outputs()) {
            ItemStack icon = outputIcon(output.material());
            if (!icon.isEmpty()) outputs.add(OutputHint.item(icon));
            search.append(materialName(output.material())).append(' ');
        }

        List<String> inputLines = new ArrayList<>(recipe.inputs().size());
        for (MaterialStack input : recipe.inputs()) {
            String line = materialName(input.material()) + " " + ScrapItem.format(input.amount());
            inputLines.add(line);
            search.append(line).append(' ');
        }

        String label = recipe.outputs().isEmpty() ? ""
            : materialName(recipe.outputs().get(0).material());
        if (label.isEmpty()) label = inputLines.isEmpty() ? recipe.getId().getPath()
            : inputLines.get(0);

        return new RecipeChoice(recipe.getId(), clip(label, 200), clip(search.toString(), 500),
            outputs, inputLines, recipe.frequency(), 0L);
    }

    /** Ingot icon when the material has one, otherwise a named scrap stack. */
    private static ItemStack outputIcon(net.minecraft.resources.ResourceLocation material) {
        ItemStack ingot = MaterialItemLookup.itemFor(material, MaterialShape.INGOT, 1);
        if (!ingot.isEmpty()) return ingot;
        return ScrapItem.create(new MaterialStack(material, MaterialShape.INGOT.quanta()), false);
    }

    private static String materialName(net.minecraft.resources.ResourceLocation material) {
        return MaterialItemLookup.display(material).getString();
    }

    private static String clip(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
