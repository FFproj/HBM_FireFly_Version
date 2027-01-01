package org.ffp.hbm1201machine.common.rbmk;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Item-irradiation table for {@code rbmk_outgasser}. The old mod exposed this through
 * {@code OutgasserRecipes}; R4b ships the first-party subset with items that exist in the port.
 * A later data-pack pass can turn this into JSON.
 */
public final class RbmkOutgasserRecipes {

    public record Recipe(Ingredient input, @Nullable ItemStack output, int tritium) {}

    private static final List<Recipe> RECIPES = new ArrayList<>();

    private RbmkOutgasserRecipes() {}

    private static void add(Ingredient input, @Nullable ItemStack output, int tritium) {
        RECIPES.add(new Recipe(input, output, tritium));
    }

    private static @Nullable Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("hbm1201resource", path));
    }

    private static void addItem(String input, @Nullable String output, int tritium) {
        Item in = item(input);
        if (in == null) return;
        Item out = output == null ? null : item(output);
        if (output != null && out == null) return;
        add(Ingredient.of(in), out == null ? null : new ItemStack(out), tritium);
    }

    static {
        // Lithium -> tritium (old block/ingot/dust/tiny dust table; the port has block/dust/tiny).
        addItem("block_lithium", null, 10_000);
        addItem("powder_lithium", null, 1_000);
        addItem("powder_lithium_tiny", null, 100);
        // Gold -> gold-198.
        add(Ingredient.of(net.minecraft.world.item.Items.GOLD_INGOT),
            new ItemStack(item("ingot_au198")), 0);
        add(Ingredient.of(net.minecraft.world.item.Items.GOLD_NUGGET),
            new ItemStack(item("nugget_au198")), 0);
        addItem("powder_gold", "powder_au198", 0);
        // Thorium -> thorium fuel.
        addItem("ingot_thorium", "ingot_thorium_fuel", 0);
        addItem("nugget_thorium", "nugget_thorium_fuel", 0);
        addItem("billet_thorium", "billet_thorium_fuel", 0);
        // Coal -> coal tar (old recipe also produced syngas; the port has no gas output).
        Item tar = item("oil_tar");
        if (tar != null) {
            add(Ingredient.of(net.minecraft.world.item.Items.COAL),
                new ItemStack(tar), 0);
            add(Ingredient.of(net.minecraft.world.item.Items.COAL_BLOCK),
                new ItemStack(tar, 9), 0);
            addItem("powder_coal", "oil_tar", 0);
        }
        // PVC -> C4.
        addItem("ingot_pvc", "ingot_c4", 0);
        // Potato -> poisonous potato.
        add(Ingredient.of(net.minecraft.world.item.Items.POTATO),
            new ItemStack(net.minecraft.world.item.Items.POISONOUS_POTATO), 0);
        // 1087: mushrooms -> mush (CE outgasser/mush_brown, mush_red).
        Item mush = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm1201machine", "mush"));
        if (mush != null) {
            add(Ingredient.of(net.minecraft.world.item.Items.BROWN_MUSHROOM), new ItemStack(mush), 0);
            add(Ingredient.of(net.minecraft.world.item.Items.RED_MUSHROOM), new ItemStack(mush), 0);
        }
        // Mushroom stew -> glowing stew (old OutgasserRecipes).
        Item glowingStew = item("glowing_stew");
        if (glowingStew != null) {
            add(Ingredient.of(net.minecraft.world.item.Items.MUSHROOM_STEW),
                new ItemStack(glowingStew), 0);
        }
    }

    public static @Nullable Recipe find(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (Recipe recipe : RECIPES) {
            if (recipe.input().test(stack)) return recipe;
        }
        return null;
    }

    public static List<Recipe> all() {
        return List.copyOf(RECIPES);
    }
}
