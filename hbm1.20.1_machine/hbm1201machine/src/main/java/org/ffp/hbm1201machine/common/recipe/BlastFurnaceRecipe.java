package org.ffp.hbm1201machine.common.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven blast-furnace recipe (old {@code BlastFurnaceRecipes}): two order-independent item
 * inputs, one output.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:blast_furnace",
 *   "inputs": [
 *     { "tag": "forge:ingots/iron" },
 *     { "item": "minecraft:coal", "count": 2 }   // count optional, default 1
 *   ],
 *   "result": { "item": "hbm1201resource:ingot_steel", "count": 1 }
 * }
 * </pre>
 */
public class BlastFurnaceRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final List<Ingredient> inputs;
    private final List<Integer> inputCounts;
    private final ItemStack result;

    public BlastFurnaceRecipe(ResourceLocation id, List<Ingredient> inputs, ItemStack result) {
        this(id, inputs, defaultCounts(inputs.size()), result);
    }

    public BlastFurnaceRecipe(ResourceLocation id, List<Ingredient> inputs,
                              List<Integer> inputCounts, ItemStack result) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.inputCounts = List.copyOf(inputCounts);
        this.result = result;
    }

    private static List<Integer> defaultCounts(int size) {
        List<Integer> counts = new ArrayList<>(size);
        for (int i = 0; i < size; i++) counts.add(1);
        return counts;
    }

    public List<Ingredient> inputs() {
        return inputs;
    }

    public List<Integer> counts() {
        return inputCounts;
    }

    public ItemStack result() {
        return result.copy();
    }

    /**
     * Counts to consume from {@code first} and {@code second} when they satisfy this recipe in
     * either order, or {@code null} when they do not match (including insufficient stack counts).
     */
    @Nullable
    public int[] takeCounts(ItemStack first, ItemStack second) {
        if (inputs.size() != 2 || first.isEmpty() || second.isEmpty()) return null;
        Ingredient a = inputs.get(0);
        Ingredient b = inputs.get(1);
        int ca = inputCounts.get(0);
        int cb = inputCounts.get(1);
        if (a.test(first) && b.test(second) && first.getCount() >= ca && second.getCount() >= cb) {
            return new int[] { ca, cb };
        }
        if (b.test(first) && a.test(second) && first.getCount() >= cb && second.getCount() >= ca) {
            return new int[] { cb, ca };
        }
        return null;
    }

    /** True when the two slot stacks satisfy the two inputs in either order. */
    public boolean matchesStacks(ItemStack first, ItemStack second) {
        return takeCounts(first, second) != null;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() >= 2
            && matchesStacks(container.getItem(0), container.getItem(1));
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return result.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.BLAST_FURNACE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.BLAST_FURNACE.get();
    }

    public static class Serializer implements RecipeSerializer<BlastFurnaceRecipe> {

        @Override
        public BlastFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<Ingredient> inputs = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            JsonArray array = GsonHelper.getAsJsonArray(json, "inputs");
            for (JsonElement element : array) {
                inputs.add(Ingredient.fromJson(element));
                counts.add(Math.max(1, GsonHelper.getAsInt(element.getAsJsonObject(), "count", 1)));
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(
                GsonHelper.getAsJsonObject(json, "result"));
            return new BlastFurnaceRecipe(id, inputs, counts, result);
        }

        @Override
        public BlastFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<Ingredient> inputs = new ArrayList<>(size);
            List<Integer> counts = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                inputs.add(Ingredient.fromNetwork(buf));
                counts.add(Math.max(1, buf.readVarInt()));
            }
            ItemStack result = buf.readItem();
            return new BlastFurnaceRecipe(id, inputs, counts, result);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BlastFurnaceRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            for (int i = 0; i < recipe.inputs.size(); i++) {
                recipe.inputs.get(i).toNetwork(buf);
                buf.writeVarInt(recipe.inputCounts.get(i));
            }
            buf.writeItem(recipe.result);
        }
    }
}
