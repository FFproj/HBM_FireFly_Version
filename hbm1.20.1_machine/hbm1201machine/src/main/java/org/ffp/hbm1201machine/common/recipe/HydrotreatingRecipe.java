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
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven hydrotreater recipe, ported from {@code HydrotreatingRecipes}: 100 mB of an oil
 * fraction plus a small amount of pressurised hydrogen yields a desulfated product and sour gas.
 */
public class HydrotreatingRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final int hydrogenAmount;
    private final int hydrogenPressure;
    private final FluidStack output1;
    private final FluidStack output2;

    public HydrotreatingRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                               int hydrogenAmount, int hydrogenPressure,
                               FluidStack output1, FluidStack output2) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = Math.max(1, inputAmount);
        this.hydrogenAmount = Math.max(1, hydrogenAmount);
        this.hydrogenPressure = Math.max(0, Math.min(5, hydrogenPressure));
        this.output1 = output1;
        this.output2 = output2;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public int hydrogenAmount() { return hydrogenAmount; }
    public int hydrogenPressure() { return hydrogenPressure; }
    public FluidStack output1() { return output1; }
    public FluidStack output2() { return output2; }

    @Nullable
    public static HydrotreatingRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (HydrotreatingRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.HYDROTREATING.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.HYDROTREATING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.HYDROTREATING.get(); }

    public static class Serializer implements RecipeSerializer<HydrotreatingRecipe> {
        @Override
        public HydrotreatingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown hydrotreating input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            int hydrogenAmount = GsonHelper.getAsInt(json, "hydrogen", 5);
            int hydrogenPressure = GsonHelper.getAsInt(json, "hydrogenPressure", 1);
            FluidStack output1 = readOutput(id, json, "output1");
            FluidStack output2 = readOutput(id, json, "output2");
            return new HydrotreatingRecipe(id, input, inputAmount, hydrogenAmount,
                hydrogenPressure, output1, output2);
        }

        private static FluidStack readOutput(ResourceLocation id, JsonObject json, String key) {
            JsonObject output = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException(
                    "Unknown " + key + " fluid in hydrotreating recipe " + id);
            }
            return new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1));
        }

        @Override
        public HydrotreatingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            int hydrogenAmount = buf.readVarInt();
            int hydrogenPressure = buf.readVarInt();
            FluidStack output1 = FluidStack.readFromPacket(buf);
            FluidStack output2 = FluidStack.readFromPacket(buf);
            return new HydrotreatingRecipe(id, input, inputAmount, hydrogenAmount,
                hydrogenPressure, output1, output2);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, HydrotreatingRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.hydrogenAmount);
            buf.writeVarInt(recipe.hydrogenPressure);
            recipe.output1.writeToPacket(buf);
            recipe.output2.writeToPacket(buf);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key == null) return null;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(key);
            // Defaulted registry: unknown ids resolve to EMPTY. Fail recipe load loudly instead of
            // silently registering a recipe that can never match.
            return fluid == null || fluid == Fluids.EMPTY ? null : fluid;
        }
    }
}
