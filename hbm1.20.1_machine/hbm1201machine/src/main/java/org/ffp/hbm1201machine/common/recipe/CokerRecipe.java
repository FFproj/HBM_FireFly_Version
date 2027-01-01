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
 * Data-driven coker recipe, ported from {@code CokerRecipes}: a quantity of input fluid yields a
 * solid coke item and an optional fluid byproduct. The coker consumes heat (TU), not FE.
 */
public class CokerRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final ItemStack output;
    private final FluidStack byproduct;

    public CokerRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount, ItemStack output,
                       FluidStack byproduct) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.output = output;
        this.byproduct = byproduct;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public ItemStack output() { return output; }
    public FluidStack byproduct() { return byproduct; }

    @Nullable
    public static CokerRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (CokerRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.COKER.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.COKER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.COKER.get(); }

    public static class Serializer implements RecipeSerializer<CokerRecipe> {
        @Override
        public CokerRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown coker input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 1);
            ItemStack output = ItemStack.EMPTY;
            if (json.has("output")) {
                JsonObject o = GsonHelper.getAsJsonObject(json, "output");
                ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(o, "item"));
                var item = itemId == null ? null : ForgeRegistries.ITEMS.getValue(itemId);
                if (item == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown coker output item in " + id);
                }
                output = new ItemStack(item, GsonHelper.getAsInt(o, "count", 1));
            }
            FluidStack byproduct = FluidStack.EMPTY;
            if (json.has("byproduct")) {
                JsonObject b = GsonHelper.getAsJsonObject(json, "byproduct");
                Fluid fluid = fluid(GsonHelper.getAsString(b, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown coker byproduct fluid in " + id);
                }
                byproduct = new FluidStack(fluid, GsonHelper.getAsInt(b, "amount", 1));
            }
            return new CokerRecipe(id, input, inputAmount, output, byproduct);
        }

        @Override
        public CokerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            ItemStack output = buf.readItem();
            FluidStack byproduct = FluidStack.readFromPacket(buf);
            return new CokerRecipe(id, input, inputAmount, output, byproduct);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CokerRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeItem(recipe.output);
            recipe.byproduct.writeToPacket(buf);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
