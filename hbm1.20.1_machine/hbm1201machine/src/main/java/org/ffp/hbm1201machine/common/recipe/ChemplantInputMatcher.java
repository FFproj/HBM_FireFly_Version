package org.ffp.hbm1201machine.common.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;
import com.fireflytech.core.api.fluid.FluidIds;
import com.fireflytech.core.api.fluid.HbmFluidTank;
import org.jetbrains.annotations.Nullable;

/**
 * Position-independent input matching for chemical-plant recipes.
 *
 * <p>The old/port behavior bound recipe input 0 to slot 0, input 1 to slot 1, etc. This helper
 * treats the three item slots and three fluid tanks as a set: any requirement may be satisfied by
 * any slot/tank, as long as each requirement gets a distinct one. Unused slots/tanks must be
 * empty, preserving the input-isolation rule.
 */
public final class ChemplantInputMatcher {

    public static final int INPUT_COUNT = 3;

    private ChemplantInputMatcher() {}

    /** Assignment of recipe input index -> actual item slot / fluid tank index. */
    public record Match(int[] itemSlots, int[] fluidTanks) {}

    @Nullable
    public static Match match(ChemicalPlantRecipe recipe, ItemStackHandler inventory,
                              int itemBase, HbmFluidTank[] tanks, int tankBase) {
        int itemCount = recipe.itemInputs().size();
        int[] itemSlots = new int[itemCount];
        boolean[] usedSlots = new boolean[INPUT_COUNT];
        if (!assignItems(recipe, inventory, itemBase, 0, usedSlots, itemSlots)) return null;
        for (int i = 0; i < INPUT_COUNT; i++) {
            if (!usedSlots[i] && !inventory.getStackInSlot(itemBase + i).isEmpty()) return null;
        }

        int fluidCount = recipe.fluidInputs().size();
        int[] fluidTanks = new int[fluidCount];
        boolean[] usedTanks = new boolean[INPUT_COUNT];
        if (!assignFluids(recipe, tanks, tankBase, 0, usedTanks, fluidTanks)) return null;
        for (int i = 0; i < INPUT_COUNT; i++) {
            if (!usedTanks[i] && !tanks[tankBase + i].isEmpty()) return null;
        }
        return new Match(itemSlots, fluidTanks);
    }

    private static boolean assignItems(ChemicalPlantRecipe recipe, ItemStackHandler inventory,
                                       int base, int requirement, boolean[] used, int[] result) {
        if (requirement >= recipe.itemInputs().size()) return true;
        Ingredient ingredient = recipe.itemInputs().get(requirement);
        int count = recipe.itemInputCounts().get(requirement);
        for (int slot = 0; slot < INPUT_COUNT; slot++) {
            if (used[slot]) continue;
            ItemStack stack = inventory.getStackInSlot(base + slot);
            if (stack.getCount() < count || !ingredient.test(stack)) continue;
            used[slot] = true;
            result[requirement] = slot;
            if (assignItems(recipe, inventory, base, requirement + 1, used, result)) return true;
            used[slot] = false;
        }
        return false;
    }

    private static boolean assignFluids(ChemicalPlantRecipe recipe, HbmFluidTank[] tanks,
                                        int base, int requirement, boolean[] used, int[] result) {
        if (requirement >= recipe.fluidInputs().size()) return true;
        FluidStack required = recipe.fluidInputs().get(requirement);
        for (int tank = 0; tank < INPUT_COUNT; tank++) {
            if (used[tank]) continue;
            HbmFluidTank candidate = tanks[base + tank];
            if (candidate.getAmount() < required.getAmount()) continue;
            if (FluidIds.canonical(candidate.getFluid())
                != FluidIds.canonical(required.getFluid())) continue;
            used[tank] = true;
            result[requirement] = tank;
            if (assignFluids(recipe, tanks, base, requirement + 1, used, result)) return true;
            used[tank] = false;
        }
        return false;
    }

    /** GUI/automation rule: any slot of the module may accept any ingredient of the recipe. */
    public static boolean itemSlotValid(ChemicalPlantRecipe recipe, ItemStack stack) {
        for (Ingredient ingredient : recipe.itemInputs()) {
            if (ingredient.test(stack)) return true;
        }
        return false;
    }

    /** Any input tank of the module may accept any fluid the recipe needs. */
    public static boolean fluidTypeValid(ChemicalPlantRecipe recipe, FluidStack stack) {
        for (FluidStack required : recipe.fluidInputs()) {
            if (FluidIds.canonical(required.getFluid())
                == FluidIds.canonical(stack.getFluid())) return true;
        }
        return false;
    }

    /**
     * Types empty tanks for a manually selected recipe and verifies that non-empty tanks belong to
     * it. Requirements are matched to tanks as a set, not by fixed index.
     */
    public static boolean applyTankTypes(ChemicalPlantRecipe recipe, HbmFluidTank[] tanks,
                                         int base) {
        int requirementCount = recipe.fluidInputs().size();
        boolean[] requirementUsed = new boolean[requirementCount];
        boolean[] tankUsed = new boolean[INPUT_COUNT];

        for (int i = 0; i < INPUT_COUNT; i++) {
            HbmFluidTank tank = tanks[base + i];
            if (tank.isEmpty()) continue;
            int matched = -1;
            for (int r = 0; r < requirementCount; r++) {
                if (requirementUsed[r]) continue;
                if (FluidIds.canonical(recipe.fluidInputs().get(r).getFluid())
                    == FluidIds.canonical(tank.getFluid())) {
                    matched = r;
                    break;
                }
            }
            if (matched < 0) return false;
            requirementUsed[matched] = true;
            tankUsed[i] = true;
        }

        for (int r = 0; r < requirementCount; r++) {
            if (requirementUsed[r]) continue;
            int target = -1;
            for (int i = 0; i < INPUT_COUNT; i++) {
                if (!tankUsed[i] && tanks[base + i].isEmpty()) {
                    target = i;
                    break;
                }
            }
            if (target < 0) return false;
            tanks[base + target].setFluid(recipe.fluidInputs().get(r).getFluid());
            tankUsed[target] = true;
        }
        return true;
    }
}
