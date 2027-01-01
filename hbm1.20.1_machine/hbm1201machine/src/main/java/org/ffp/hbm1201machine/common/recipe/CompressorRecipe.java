package org.ffp.hbm1201machine.common.recipe;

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
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven compressor recipe, keyed by (input fluid, input pressure). Mirrors old
 * {@code CompressorRecipes}: the compressor's compression setting selects the input pressure.
 */
public class CompressorRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final int inputPressure;
    private final Fluid outputFluid;
    private final int outputAmount;
    private final int outputPressure;
    private final int duration;

    public CompressorRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount, int inputPressure,
                            Fluid outputFluid, int outputAmount, int outputPressure, int duration) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.inputPressure = inputPressure;
        this.outputFluid = outputFluid;
        this.outputAmount = outputAmount;
        this.outputPressure = outputPressure;
        this.duration = duration;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public int inputPressure() { return inputPressure; }
    public Fluid outputFluid() { return outputFluid; }
    public int outputAmount() { return outputAmount; }
    public int outputPressure() { return outputPressure; }
    public int duration() { return duration; }

    @Nullable
    public static CompressorRecipe find(Level level, Fluid fluid, int pressure) {
        if (fluid == null) return null;
        for (CompressorRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COMPRESSOR.get())) {
            if (recipe.inputFluid == fluid && recipe.inputPressure == pressure) return recipe;
        }
        return null;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return false; // item-less recipe; the behaviour uses find()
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
        return ModRecipeTypes.COMPRESSOR_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.COMPRESSOR.get();
    }

    public static class Serializer implements RecipeSerializer<CompressorRecipe> {
        @Override
        public CompressorRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "inputFluid"));
            Fluid output = fluid(GsonHelper.getAsString(json, "outputFluid"));
            if (input == null || output == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown compressor fluid in " + id);
            }
            return new CompressorRecipe(id, input,
                GsonHelper.getAsInt(json, "inputAmount", 1_000),
                GsonHelper.getAsInt(json, "inputPressure", 0),
                output,
                GsonHelper.getAsInt(json, "outputAmount", 1_000),
                GsonHelper.getAsInt(json, "outputPressure", 1),
                GsonHelper.getAsInt(json, "duration", 100));
        }

        @Override
        public CompressorRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            Fluid output = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            return new CompressorRecipe(id, input, buf.readVarInt(), buf.readVarInt(),
                output, buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CompressorRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.outputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.inputPressure);
            buf.writeVarInt(recipe.outputAmount);
            buf.writeVarInt(recipe.outputPressure);
            buf.writeVarInt(recipe.duration);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
