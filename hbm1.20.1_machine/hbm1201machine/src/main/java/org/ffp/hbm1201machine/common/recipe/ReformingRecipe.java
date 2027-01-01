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
 * Data-driven catalytic reforming recipe, ported from {@code ReformingRecipes}: 100 mB of input
 * yields three fluid outputs. The machine consumes 20,000 FE per operation and requires the
 * catalytic converter item in its catalyst slot.
 */
public class ReformingRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final FluidStack output1;
    private final FluidStack output2;
    private final FluidStack output3;

    public ReformingRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                           FluidStack output1, FluidStack output2, FluidStack output3) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.output1 = output1;
        this.output2 = output2;
        this.output3 = output3;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public FluidStack output1() { return output1; }
    public FluidStack output2() { return output2; }
    public FluidStack output3() { return output3; }

    @Nullable
    public static ReformingRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (ReformingRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.REFORMING.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.REFORMING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.REFORMING.get(); }

    public static class Serializer implements RecipeSerializer<ReformingRecipe> {
        @Override
        public ReformingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown reforming input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            FluidStack output1 = readOutput(id, json, "output1");
            FluidStack output2 = readOutput(id, json, "output2");
            FluidStack output3 = readOutput(id, json, "output3");
            return new ReformingRecipe(id, input, inputAmount, output1, output2, output3);
        }

        private static FluidStack readOutput(ResourceLocation id, JsonObject json, String key) {
            JsonObject output = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown " + key + " fluid in reforming recipe " + id);
            }
            return new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1));
        }

        @Override
        public ReformingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            FluidStack output1 = FluidStack.readFromPacket(buf);
            FluidStack output2 = FluidStack.readFromPacket(buf);
            FluidStack output3 = FluidStack.readFromPacket(buf);
            return new ReformingRecipe(id, input, inputAmount, output1, output2, output3);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ReformingRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            recipe.output1.writeToPacket(buf);
            recipe.output2.writeToPacket(buf);
            recipe.output3.writeToPacket(buf);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
