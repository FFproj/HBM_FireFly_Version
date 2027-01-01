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
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Data-driven solidification recipe (old {@code SolidificationRecipes}): one fluid amount yields
 * one item. The machine's FE cost and process time are constants.
 */
public class SolidificationRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final ItemStack result;

    public SolidificationRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                                ItemStack result) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.result = result;
    }

    public Fluid inputFluid() {
        return inputFluid;
    }

    public int inputAmount() {
        return inputAmount;
    }

    public ItemStack result() {
        return result;
    }

    @Nullable
    public static SolidificationRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        Fluid canonical = FluidIds.canonical(fluid);
        for (SolidificationRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.SOLIDIFICATION.get())) {
            if (FluidIds.canonical(recipe.inputFluid) == canonical) return recipe;
        }
        return null;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return false;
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
        return ModRecipeTypes.SOLIDIFICATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SOLIDIFICATION.get();
    }

    public static class Serializer implements RecipeSerializer<SolidificationRecipe> {
        @Override
        public SolidificationRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject in = GsonHelper.getAsJsonObject(json, "input");
            Fluid fluid = fluid(GsonHelper.getAsString(in, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown solidification input fluid in " + id);
            }
            int amount = GsonHelper.getAsInt(in, "amount", 1);
            ItemStack output = ShapedRecipe.itemStackFromJson(
                GsonHelper.getAsJsonObject(json, "output"));
            return new SolidificationRecipe(id, fluid, amount, output);
        }

        @Override
        public SolidificationRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int amount = buf.readVarInt();
            ItemStack output = buf.readItem();
            return new SolidificationRecipe(id, fluid, amount, output);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, SolidificationRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeItem(recipe.result);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }

    public static List<SolidificationRecipe> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SOLIDIFICATION.get());
    }
}
