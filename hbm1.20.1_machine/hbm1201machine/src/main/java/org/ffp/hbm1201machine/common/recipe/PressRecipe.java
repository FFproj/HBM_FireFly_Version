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
import org.ffp.hbm1201resource.common.item.StampType;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven press recipe (D25): one ingredient plus a stamp type produces one result.
 *
 * <p>The recipe container only carries the ingredient; the stamp is an item in the machine's
 * stamp slot, so {@link #matches} checks the ingredient and the behaviour filters by
 * {@link #stamp()}. Lookup happens only when a new operation starts, not every tick.
 */
public class PressRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient input;
    private final StampType stamp;
    private final ItemStack result;

    public PressRecipe(ResourceLocation id, Ingredient input, StampType stamp, ItemStack result) {
        this.id = id;
        this.input = input;
        this.stamp = stamp;
        this.result = result;
    }

    public StampType stamp() {
        return stamp;
    }

    public Ingredient input() {
        return input;
    }

    public ItemStack result() {
        return result.copy();
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return inv.getContainerSize() >= 1 && input.test(inv.getItem(0));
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
        return ModRecipeTypes.PRESS_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.PRESS.get();
    }

    /** Find the recipe for an ingredient + stamp type, or {@code null}. */
    @Nullable
    public static PressRecipe find(Level level, ItemStack input, StampType stamp) {
        if (input.isEmpty() || stamp == null) return null;
        for (PressRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PRESS.get())) {
            if (recipe.stamp == stamp && recipe.input.test(input)) return recipe;
        }
        return null;
    }

    public static class Serializer implements RecipeSerializer<PressRecipe> {
        @Override
        public PressRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(json.get("ingredient"));
            StampType stamp = StampType.valueOf(GsonHelper.getAsString(json, "stamp").toUpperCase());
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new PressRecipe(id, input, stamp, result);
        }

        @Override
        public PressRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            StampType stamp = buf.readEnum(StampType.class);
            ItemStack result = buf.readItem();
            return new PressRecipe(id, input, stamp, result);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PressRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeEnum(recipe.stamp);
            buf.writeItem(recipe.result);
        }
    }
}
