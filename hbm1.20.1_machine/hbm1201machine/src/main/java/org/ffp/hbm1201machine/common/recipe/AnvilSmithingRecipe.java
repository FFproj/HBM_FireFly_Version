package org.ffp.hbm1201machine.common.recipe;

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
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven anvil smithing recipe (old {@code AnvilSmithingRecipe} / construction recipes).
 * One or two input ingredients with required counts, a tier requirement, and one result stack.
 * Slot order is irrelevant, matching the old {@code shapeless} behaviour of construction recipes.
 */
public class AnvilSmithingRecipe implements Recipe<SimpleContainer> {

    public record Input(Ingredient ingredient, int count) {
    }

    private final ResourceLocation id;
    private final int tier;
    private final List<Input> inputs;
    private final ItemStack result;

    public AnvilSmithingRecipe(ResourceLocation id, int tier, List<Input> inputs, ItemStack result) {
        this.id = id;
        this.tier = Math.max(1, tier);
        this.inputs = List.copyOf(inputs);
        this.result = result.copy();
    }

    public int tier() {
        return tier;
    }

    public List<Input> inputs() {
        return inputs;
    }

    public ItemStack result() {
        return result.copy();
    }

    /**
     * Which slot feeds each input, or {@code null} when the recipe does not match.
     * Returned indices are parallel to {@link #inputs()}.
     */
    @Nullable
    public int[] matchSlots(ItemStack left, ItemStack right, int anvilTier) {
        if (anvilTier < tier) return null;
        if (inputs.size() == 1) {
            // A one-input recipe only applies when the other slot is empty, otherwise it would
            // shadow every two-input recipe that shares one of its ingredients.
            if (matches(inputs.get(0), left) && (right == null || right.isEmpty())) {
                return new int[]{0};
            }
            if (matches(inputs.get(0), right) && (left == null || left.isEmpty())) {
                return new int[]{1};
            }
            return null;
        }
        if (inputs.size() == 2) {
            Input first = inputs.get(0);
            Input second = inputs.get(1);
            if (matches(first, left) && matches(second, right)) return new int[]{0, 1};
            if (matches(first, right) && matches(second, left)) return new int[]{1, 0};
        }
        return null;
    }

    private static boolean matches(Input input, ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && stack.getCount() >= input.count()
            && input.ingredient().test(stack);
    }

    /** Removes the matched input counts from a two-slot container. */
    public void consume(SimpleContainer slots) {
        int[] mapping = matchSlots(slots.getItem(0), slots.getItem(1), Integer.MAX_VALUE);
        if (mapping == null) return;
        for (int i = 0; i < mapping.length; i++) {
            slots.removeItem(mapping[i], inputs.get(i).count());
        }
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return false; // matched through matchSlots by the anvil menu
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
        return ModRecipeTypes.ANVIL_SMITHING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ANVIL_SMITHING.get();
    }

    public static class Serializer implements RecipeSerializer<AnvilSmithingRecipe> {

        @Override
        public AnvilSmithingRecipe fromJson(ResourceLocation id, JsonObject json) {
            int tier = GsonHelper.getAsInt(json, "tier", 1);
            List<Input> inputs = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "inputs")) {
                JsonObject input = element.getAsJsonObject();
                Ingredient ingredient = Ingredient.fromJson(
                    GsonHelper.getAsJsonObject(input, "ingredient"));
                int count = Math.max(1, GsonHelper.getAsInt(input, "count", 1));
                inputs.add(new Input(ingredient, count));
            }
            ItemStack result = CraftingHelper.getItemStack(
                GsonHelper.getAsJsonObject(json, "result"), true);
            return new AnvilSmithingRecipe(id, tier, inputs, result);
        }

        @Override
        public AnvilSmithingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int tier = buf.readVarInt();
            int size = buf.readVarInt();
            List<Input> inputs = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                Ingredient ingredient = Ingredient.fromNetwork(buf);
                inputs.add(new Input(ingredient, buf.readVarInt()));
            }
            ItemStack result = buf.readItem();
            return new AnvilSmithingRecipe(id, tier, inputs, result);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AnvilSmithingRecipe recipe) {
            buf.writeVarInt(recipe.tier);
            buf.writeVarInt(recipe.inputs.size());
            for (Input input : recipe.inputs) {
                input.ingredient().toNetwork(buf);
                buf.writeVarInt(input.count());
            }
            buf.writeItem(recipe.result);
        }
    }
}
