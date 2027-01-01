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

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven centrifuge recipe (old {@code CentrifugeRecipes}): one input, up to four outputs in
 * fixed slots.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:centrifuge",
 *   "input": { "tag": "forge:ores/iron" },
 *   "results": [
 *     { "item": "hbm1201resource:powder_iron", "count": 1 },
 *     { "item": "hbm1201resource:powder_iron", "count": 1 },
 *     { "item": "hbm1201resource:powder_iron", "count": 1 },
 *     { "item": "minecraft:gravel", "count": 1 }
 *   ]
 * }
 * </pre>
 */
public class CentrifugeRecipe implements Recipe<SimpleContainer> {

    public static final int MAX_OUTPUTS = 4;

    private final ResourceLocation id;
    private final Ingredient input;
    private final List<ItemStack> results;

    public CentrifugeRecipe(ResourceLocation id, Ingredient input, List<ItemStack> results) {
        this.id = id;
        this.input = input;
        this.results = List.copyOf(results);
    }

    public Ingredient input() {
        return input;
    }

    public ItemStack result(int index) {
        return index >= 0 && index < results.size() ? results.get(index).copy() : ItemStack.EMPTY;
    }

    public int resultCount() {
        return results.size();
    }

    public ItemStack resultFor(ItemStack stack) {
        return input.test(stack) ? result(0) : ItemStack.EMPTY;
    }

    public boolean matchesStack(ItemStack stack) {
        return !stack.isEmpty() && input.test(stack);
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() > 0 && matchesStack(container.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return resultFor(container.getItem(0));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return result(0);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.CENTRIFUGE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CENTRIFUGE.get();
    }

    public static class Serializer implements RecipeSerializer<CentrifugeRecipe> {

        @Override
        public CentrifugeRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
            JsonArray array = GsonHelper.getAsJsonArray(json, "results");
            List<ItemStack> results = new ArrayList<>();
            for (JsonElement element : array) {
                results.add(ShapedRecipe.itemStackFromJson(element.getAsJsonObject()));
            }
            return new CentrifugeRecipe(id, input, results);
        }

        @Override
        public CentrifugeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            int size = buf.readVarInt();
            List<ItemStack> results = new ArrayList<>(size);
            for (int i = 0; i < size; i++) results.add(buf.readItem());
            return new CentrifugeRecipe(id, input, results);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CentrifugeRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeVarInt(recipe.results.size());
            for (ItemStack stack : recipe.results) buf.writeItem(stack);
        }
    }
}
