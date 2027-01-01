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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven fraction tower recipe, ported from {@code FractionRecipes}: 100 mB input yields
 * two fixed outputs. The tower has no power or item slots.
 */
public class FractionRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final List<FluidStack> outputs;

    public FractionRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                          List<FluidStack> outputs) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.outputs = List.copyOf(outputs);
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public List<FluidStack> outputs() { return outputs; }

    @Nullable
    public static FractionRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (FractionRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.FRACTION.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return false; // fluid-only recipe; the behaviour uses find()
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
        return ModRecipeTypes.FRACTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.FRACTION.get();
    }

    public static class Serializer implements RecipeSerializer<FractionRecipe> {
        @Override
        public FractionRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown fraction input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            List<FluidStack> outputs = new ArrayList<>(array.size());
            for (JsonElement element : array) {
                JsonObject output = element.getAsJsonObject();
                Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown fraction output fluid in " + id);
                }
                outputs.add(new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1)));
            }
            if (outputs.size() != 2) {
                throw new com.google.gson.JsonSyntaxException(
                    "Fraction recipe " + id + " must have exactly 2 outputs");
            }
            return new FractionRecipe(id, input, inputAmount, outputs);
        }

        @Override
        public FractionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            int count = buf.readVarInt();
            List<FluidStack> outputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                outputs.add(new FluidStack(fluid, buf.readVarInt()));
            }
            return new FractionRecipe(id, input, inputAmount, outputs);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, FractionRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.outputs.size());
            for (FluidStack output : recipe.outputs) {
                buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(output.getFluid()));
                buf.writeVarInt(output.getAmount());
            }
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
