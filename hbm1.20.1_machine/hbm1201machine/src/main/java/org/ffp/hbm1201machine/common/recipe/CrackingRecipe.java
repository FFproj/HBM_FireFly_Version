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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven catalytic cracking recipe, ported from {@code CrackingRecipes}: 100 mB of the input
 * plus 200 mB of steam yields up to two fluid outputs and 2 mB of spent steam.
 */
public class CrackingRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final int steamAmount;
    private final FluidStack output1;
    private final FluidStack output2;

    public CrackingRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount, int steamAmount,
                          FluidStack output1, FluidStack output2) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.steamAmount = steamAmount;
        this.output1 = output1;
        this.output2 = output2;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public int steamAmount() { return steamAmount; }
    public FluidStack output1() { return output1; }
    public FluidStack output2() { return output2; }

    @Nullable
    public static CrackingRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (CrackingRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRACKING.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.CRACKING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.CRACKING.get(); }

    public static class Serializer implements RecipeSerializer<CrackingRecipe> {
        @Override
        public CrackingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown cracking input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            int steamAmount = GsonHelper.getAsInt(json, "steamAmount", 200);
            FluidStack output1 = readOutput(id, json, "output1", false);
            FluidStack output2 = readOutput(id, json, "output2", true);
            return new CrackingRecipe(id, input, inputAmount, steamAmount, output1, output2);
        }

        private static FluidStack readOutput(ResourceLocation id, JsonObject json, String key, boolean optional) {
            if (!json.has(key)) {
                if (optional) return FluidStack.EMPTY;
                throw new com.google.gson.JsonSyntaxException("Missing " + key + " in cracking recipe " + id);
            }
            JsonObject output = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown " + key + " fluid in cracking recipe " + id);
            }
            return new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1));
        }

        @Override
        public CrackingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            int steamAmount = buf.readVarInt();
            FluidStack output1 = FluidStack.readFromPacket(buf);
            FluidStack output2 = FluidStack.readFromPacket(buf);
            return new CrackingRecipe(id, input, inputAmount, steamAmount, output1, output2);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CrackingRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.steamAmount);
            recipe.output1.writeToPacket(buf);
            recipe.output2.writeToPacket(buf);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
