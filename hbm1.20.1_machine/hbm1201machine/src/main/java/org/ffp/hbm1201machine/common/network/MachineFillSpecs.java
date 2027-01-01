package org.ffp.hbm1201machine.common.network;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.PrecAssRecipe;
import org.ffp.hbm1201machine.common.recipe.SolderingRecipe;

import java.util.ArrayList;
import java.util.List;

/**
 * Recipe-specific extraction for the JEI machine fill. {@code needsFluid} means the item part can
 * still be transferred, but the recipe also needs a fluid the transfer cannot provide; the client
 * shows a cosmetic warning instead of blocking the button.
 */
public final class MachineFillSpecs {

    public record FillPlan(List<MachineFillLogic.Spec> specs, boolean needsFluid) {
    }

    private MachineFillSpecs() {
    }

    public static FillPlan assembly(AssemblyRecipe recipe) {
        List<MachineFillLogic.Spec> specs = new ArrayList<>();
        for (AssemblyRecipe.IngredientSpec spec : recipe.inputs()) {
            specs.add(new MachineFillLogic.Spec(spec.ingredient(), spec.count()));
        }
        return new FillPlan(specs, recipe.fluidInput() != null);
    }

    public static FillPlan precass(PrecAssRecipe recipe) {
        List<MachineFillLogic.Spec> specs = new ArrayList<>();
        for (PrecAssRecipe.IngredientSpec spec : recipe.inputs()) {
            specs.add(new MachineFillLogic.Spec(spec.ingredient(), spec.count()));
        }
        return new FillPlan(specs, recipe.fluidInput() != null);
    }

    public static FillPlan soldering(SolderingRecipe recipe) {
        SolderingRecipe.FluidSpec fluid = recipe.fluid();
        boolean needsFluid = fluid != null && fluid.fluid() != null
            && fluid.fluid() != Fluids.EMPTY && fluid.amount() > 0;
        List<MachineFillLogic.Spec> specs = new ArrayList<>();
        addAll(specs, recipe.toppings());
        addAll(specs, recipe.pcb());
        addAll(specs, recipe.solder());
        return new FillPlan(specs, needsFluid);
    }

    public static FillPlan chemicalPlant(ChemicalPlantRecipe recipe) {
        boolean needsFluid = false;
        for (FluidStack stack : recipe.fluidInputs()) {
            if (stack != null && !stack.isEmpty()) {
                needsFluid = true;
                break;
            }
        }
        List<MachineFillLogic.Spec> specs = new ArrayList<>();
        List<Ingredient> items = recipe.itemInputs();
        List<Integer> counts = recipe.itemInputCounts();
        for (int i = 0; i < items.size(); i++) {
            int count = i < counts.size() ? counts.get(i) : 1;
            specs.add(new MachineFillLogic.Spec(items.get(i), count));
        }
        return new FillPlan(specs, needsFluid);
    }

    public static FillPlan anvilSmithing(AnvilSmithingRecipe recipe) {
        List<MachineFillLogic.Spec> specs = new ArrayList<>();
        for (AnvilSmithingRecipe.Input input : recipe.inputs()) {
            specs.add(new MachineFillLogic.Spec(input.ingredient(), input.count()));
        }
        return new FillPlan(specs, false);
    }

    private static void addAll(List<MachineFillLogic.Spec> specs,
                               List<SolderingRecipe.IngredientSpec> source) {
        for (SolderingRecipe.IngredientSpec spec : source) {
            specs.add(new MachineFillLogic.Spec(spec.ingredient(), spec.count()));
        }
    }
}
