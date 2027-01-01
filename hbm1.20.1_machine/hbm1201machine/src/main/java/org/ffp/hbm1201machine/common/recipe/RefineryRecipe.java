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
 * Data-driven refinery recipe, ported from {@code RefineryRecipes}: 100 mB hot oil yields four
 * fluids and one solid item every ten operations. The machine consumes 5 FE per operation.
 */
public class RefineryRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final int energy;
    private final List<FluidStack> outputs;
    private final ItemStack solid;

    public RefineryRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount, int energy,
                          List<FluidStack> outputs, ItemStack solid) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.energy = energy;
        this.outputs = List.copyOf(outputs);
        this.solid = solid;
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public int energy() { return energy; }
    public List<FluidStack> outputs() { return outputs; }
    public ItemStack solid() { return solid; }

    @Nullable
    public static RefineryRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (RefineryRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.REFINERY.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.REFINERY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.REFINERY.get(); }

    public static class Serializer implements RecipeSerializer<RefineryRecipe> {
        @Override
        public RefineryRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown refinery input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            int energy = GsonHelper.getAsInt(json, "energy", 5);
            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            List<FluidStack> outputs = new ArrayList<>(array.size());
            for (JsonElement element : array) {
                JsonObject output = element.getAsJsonObject();
                Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown refinery output fluid in " + id);
                }
                outputs.add(new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1)));
            }
            if (outputs.size() != 4) {
                throw new com.google.gson.JsonSyntaxException(
                    "Refinery recipe " + id + " must have exactly 4 fluid outputs");
            }
            ItemStack solid = ItemStack.EMPTY;
            if (json.has("solid")) {
                JsonObject s = GsonHelper.getAsJsonObject(json, "solid");
                ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(s, "item"));
                var item = itemId == null ? null : ForgeRegistries.ITEMS.getValue(itemId);
                if (item == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown refinery solid item in " + id);
                }
                solid = new ItemStack(item, GsonHelper.getAsInt(s, "count", 1));
            }
            return new RefineryRecipe(id, input, inputAmount, energy, outputs, solid);
        }

        @Override
        public RefineryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            int energy = buf.readVarInt();
            int count = buf.readVarInt();
            List<FluidStack> outputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                outputs.add(new FluidStack(fluid, buf.readVarInt()));
            }
            ItemStack solid = buf.readItem();
            return new RefineryRecipe(id, input, inputAmount, energy, outputs, solid);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, RefineryRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.energy);
            buf.writeVarInt(recipe.outputs.size());
            for (FluidStack output : recipe.outputs) {
                buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(output.getFluid()));
                buf.writeVarInt(output.getAmount());
            }
            buf.writeItem(recipe.solid);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
