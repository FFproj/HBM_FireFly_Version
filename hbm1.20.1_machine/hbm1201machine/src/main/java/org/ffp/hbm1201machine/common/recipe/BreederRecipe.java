package org.ffp.hbm1201machine.common.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;

import java.util.List;

/**
 * Data-driven breeding reaction (old {@code BreederRecipes.BreederRecipe}): one rod type is
 * converted into another after reaching the required flux.
 */
public class BreederRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient input;
    private final int flux;
    private final ItemStack output;

    public BreederRecipe(ResourceLocation id, Ingredient input, int flux, ItemStack output) {
        this.id = id;
        this.input = input;
        this.flux = Math.max(1, flux);
        this.output = output.copy();
    }

    public Ingredient input() { return input; }
    public int flux() { return flux; }
    public ItemStack output() { return output; }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.BREEDER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.BREEDER.get(); }

    public static class Serializer implements RecipeSerializer<BreederRecipe> {
        @Override
        public BreederRecipe fromJson(ResourceLocation id, JsonObject json) {
            var element = GsonHelper.getAsJsonObject(json, "input");
            Ingredient input = Ingredient.fromJson(element);
            int flux = GsonHelper.getAsInt(json, "flux", 100);
            Item item = item(GsonHelper.getAsString(GsonHelper.getAsJsonObject(json, "output"),
                "item"));
            int count = GsonHelper.getAsInt(GsonHelper.getAsJsonObject(json, "output"),
                "count", 1);
            return new BreederRecipe(id, input, flux, new ItemStack(item, Math.max(1, count)));
        }

        @Override
        public BreederRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            int flux = buf.readVarInt();
            ItemStack output = buf.readItem();
            return new BreederRecipe(id, input, flux, output);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BreederRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeVarInt(recipe.flux);
            buf.writeItem(recipe.output);
        }

        private static Item item(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
            if (item == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown breeder item " + id);
            }
            return item;
        }
    }
}
