package org.ffp.hbm1201machine.common.recipe;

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

/**
 * Data-driven ore→dust crushing recipe (P1 #8). A single {@link Ingredient} input; the result,
 * per-operation FE cost and duration live in the JSON, so the crusher no longer hardcodes which
 * ore maps to which dust (also removes the machine module's cross-module item import).
 */
public class CrushingRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int energy;          // FE consumed per operation
    private final int processingTime;  // ticks per operation

    public CrushingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int energy, int processingTime) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
        this.energy = energy;
        this.processingTime = processingTime;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return inv.getContainerSize() >= 1 && ingredient.test(inv.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer inv, RegistryAccess access) {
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
        return ModRecipeTypes.CRUSHING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CRUSHING.get();
    }

    public Ingredient ingredient() {
        return ingredient;
    }

    public int energy() {
        return energy;
    }

    public int processingTime() {
        return processingTime;
    }

    public static class Serializer implements RecipeSerializer<CrushingRecipe> {

        @Override
        public CrushingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            int energy = GsonHelper.getAsInt(json, "energy", 200);
            int processingTime = GsonHelper.getAsInt(json, "processingTime", 100);
            return new CrushingRecipe(id, ingredient, result, energy, processingTime);
        }

        @Override
        public CrushingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            int energy = buf.readVarInt();
            int processingTime = buf.readVarInt();
            return new CrushingRecipe(id, ingredient, result, energy, processingTime);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CrushingRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.energy);
            buf.writeVarInt(recipe.processingTime);
        }
    }
}
