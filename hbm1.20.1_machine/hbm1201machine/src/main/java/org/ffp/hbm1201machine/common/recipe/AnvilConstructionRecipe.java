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

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven anvil construction recipe (old {@code AnvilConstructionRecipe}). Unlike the
 * two-slot smithing recipe, construction recipes have 1..N inputs and 1..N chance outputs and
 * are meant to be crafted from the player's inventory through a recipe list GUI. The recipe
 * itself only describes the data; matching/consumption lives in the anvil construction handler.
 */
public class AnvilConstructionRecipe implements Recipe<SimpleContainer> {

    public record Input(Ingredient ingredient, int count) {
    }

    public record Output(ItemStack stack, float chance) {
    }

    private final ResourceLocation id;
    private final int tierLower;
    private final int tierUpper;
    private final List<Input> inputs;
    private final List<Output> outputs;

    public AnvilConstructionRecipe(ResourceLocation id, int tierLower, int tierUpper,
                                   List<Input> inputs, List<Output> outputs) {
        this.id = id;
        this.tierLower = Math.max(1, tierLower);
        this.tierUpper = tierUpper;
        this.inputs = List.copyOf(inputs);
        this.outputs = List.copyOf(outputs);
    }

    public int tierLower() {
        return tierLower;
    }

    /** Upper tier bound, or a negative value when unbounded. */
    public int tierUpper() {
        return tierUpper;
    }

    public List<Input> inputs() {
        return inputs;
    }

    public List<Output> outputs() {
        return outputs;
    }

    /** Old {@code isTierValid}: lower bound always, optional inclusive upper bound. */
    public boolean isTierValid(int tier) {
        return tier >= tierLower && (tierUpper < 0 || tier <= tierUpper);
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return false; // matched by the construction handler against the player inventory
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack().copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.ANVIL_CONSTRUCTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ANVIL_CONSTRUCTION.get();
    }

    public static class Serializer implements RecipeSerializer<AnvilConstructionRecipe> {

        @Override
        public AnvilConstructionRecipe fromJson(ResourceLocation id, JsonObject json) {
            int tierLower = GsonHelper.getAsInt(json, "tier", 1);
            int tierUpper = GsonHelper.getAsInt(json, "tier_upper", -1);
            List<Input> inputs = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "inputs")) {
                JsonObject input = element.getAsJsonObject();
                Ingredient ingredient = Ingredient.fromJson(
                    GsonHelper.getAsJsonObject(input, "ingredient"));
                int count = Math.max(1, GsonHelper.getAsInt(input, "count", 1));
                inputs.add(new Input(ingredient, count));
            }
            List<Output> outputs = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "outputs")) {
                JsonObject output = element.getAsJsonObject();
                ItemStack stack = CraftingHelper.getItemStack(output, true);
                float chance = GsonHelper.getAsFloat(output, "chance", 1.0F);
                outputs.add(new Output(stack, chance));
            }
            return new AnvilConstructionRecipe(id, tierLower, tierUpper, inputs, outputs);
        }

        @Override
        public AnvilConstructionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int tierLower = buf.readVarInt();
            int tierUpper = buf.readVarInt();
            int inputCount = buf.readVarInt();
            List<Input> inputs = new ArrayList<>(inputCount);
            for (int i = 0; i < inputCount; i++) {
                Ingredient ingredient = Ingredient.fromNetwork(buf);
                inputs.add(new Input(ingredient, buf.readVarInt()));
            }
            int outputCount = buf.readVarInt();
            List<Output> outputs = new ArrayList<>(outputCount);
            for (int i = 0; i < outputCount; i++) {
                outputs.add(new Output(buf.readItem(), buf.readFloat()));
            }
            return new AnvilConstructionRecipe(id, tierLower, tierUpper, inputs, outputs);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AnvilConstructionRecipe recipe) {
            buf.writeVarInt(recipe.tierLower);
            buf.writeVarInt(recipe.tierUpper);
            buf.writeVarInt(recipe.inputs.size());
            for (Input input : recipe.inputs) {
                input.ingredient().toNetwork(buf);
                buf.writeVarInt(input.count());
            }
            buf.writeVarInt(recipe.outputs.size());
            for (Output output : recipe.outputs) {
                buf.writeItem(output.stack());
                buf.writeFloat(output.chance());
            }
        }
    }
}
