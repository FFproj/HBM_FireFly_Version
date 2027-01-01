package org.ffp.hbm1201machine.common.recipe;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Inventory-based crafting for {@link AnvilConstructionRecipe}. Ported from the old
 * {@code AnvilCraftPacket} + {@code InventoryUtil.doesPlayerHaveAStacks/giveChanceStacksToPlayer}:
 * inputs are taken from the player's inventory (main + offhand), outputs are rolled per entry.
 */
public final class AnvilConstructionCrafting {

    private AnvilConstructionCrafting() {
    }

    /** True when the player holds every input in the required quantity. */
    public static boolean canCraft(Player player, AnvilConstructionRecipe recipe) {
        for (AnvilConstructionRecipe.Input input : recipe.inputs()) {
            if (count(player, input.ingredient()) < input.count()) return false;
        }
        return true;
    }

    /**
     * Crafts {@code mode == 1} repeatedly (old packet semantics: up to 64 crafts, or until the
     * first output cannot stack) until the inventory is exhausted. Returns the crafts performed.
     */
    public static int craft(Player player, AnvilConstructionRecipe recipe, int mode,
                            RandomSource random) {
        int times = 1;
        if (mode == 1) {
            if (recipe.outputs().size() > 1) {
                times = 64;
            } else if (!recipe.outputs().isEmpty()) {
                ItemStack first = recipe.outputs().get(0).stack();
                times = Math.max(1, first.getMaxStackSize() / Math.max(1, first.getCount()));
            }
        }
        int crafted = 0;
        for (int i = 0; i < times; i++) {
            if (!canCraft(player, recipe)) break;
            for (AnvilConstructionRecipe.Input input : recipe.inputs()) {
                consume(player, input.ingredient(), input.count());
            }
            for (AnvilConstructionRecipe.Output output : recipe.outputs()) {
                if (output.chance() >= 1.0F || random.nextFloat() < output.chance()) {
                    give(player, output.stack().copy());
                }
            }
            crafted++;
        }
        if (crafted > 0) {
            player.getInventory().setChanged();
        }
        return crafted;
    }

    private static int count(Player player, Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && ingredient.test(stack)) total += stack.getCount();
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && ingredient.test(offhand)) total += offhand.getCount();
        return total;
    }

    private static void consume(Player player, Ingredient ingredient, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !ingredient.test(stack)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        if (remaining > 0) {
            ItemStack offhand = player.getOffhandItem();
            if (!offhand.isEmpty() && ingredient.test(offhand)) {
                offhand.shrink(Math.min(remaining, offhand.getCount()));
            }
        }
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
