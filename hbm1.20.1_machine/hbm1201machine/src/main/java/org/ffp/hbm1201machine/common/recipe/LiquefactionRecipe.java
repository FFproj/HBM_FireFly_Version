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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Data-driven liquefaction recipe (old {@code LiquefactionRecipes}): one item yields one fluid.
 * The machine's FE cost and process time are constants, so the recipe only stores the conversion.
 */
public class LiquefactionRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient input;
    private final FluidStack output;

    public LiquefactionRecipe(ResourceLocation id, Ingredient input, FluidStack output) {
        this.id = id;
        this.input = input;
        this.output = output;
    }

    public Ingredient input() {
        return input;
    }

    public FluidStack output() {
        return output;
    }

    @Nullable
    public static LiquefactionRecipe find(Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (LiquefactionRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.LIQUEFACTION.get())) {
            if (recipe.input.test(stack)) return recipe;
        }
        return null;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return inv.getContainerSize() > 0 && input.test(inv.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer inv, RegistryAccess access) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return ItemStack.EMPTY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.LIQUEFACTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.LIQUEFACTION.get();
    }

    public static class Serializer implements RecipeSerializer<LiquefactionRecipe> {
        @Override
        public LiquefactionRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(json.get("input"));
            if (input.isEmpty()) {
                throw new com.google.gson.JsonSyntaxException("Empty liquefaction input in " + id);
            }
            JsonObject out = GsonHelper.getAsJsonObject(json, "output");
            Fluid fluid = fluid(GsonHelper.getAsString(out, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown liquefaction output fluid in " + id);
            }
            int amount = GsonHelper.getAsInt(out, "amount", 1);
            return new LiquefactionRecipe(id, input, new FluidStack(fluid, amount));
        }

        @Override
        public LiquefactionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            FluidStack output = buf.readFluidStack();
            return new LiquefactionRecipe(id, input, output);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, LiquefactionRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeFluidStack(recipe.output);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }

    /** JSON list helper for future bulk loading. */
    public static List<LiquefactionRecipe> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.LIQUEFACTION.get());
    }
}
