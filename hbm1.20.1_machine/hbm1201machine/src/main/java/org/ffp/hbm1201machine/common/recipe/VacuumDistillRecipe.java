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
 * Data-driven vacuum-distillation recipe, keyed by the pressure-2 input fluid. Ported from
 * {@code VacuumRefineryRecipes}: 100 mB input yields four fixed outputs (heavy/reformate/light/gas)
 * and costs 10,000 FE per operation.
 */
public class VacuumDistillRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final int energy;
    private final List<FluidStack> outputs;

    public VacuumDistillRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                               int energy, List<FluidStack> outputs) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.energy = energy;
        this.outputs = List.copyOf(outputs);
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public int energy() { return energy; }
    public List<FluidStack> outputs() { return outputs; }

    @Nullable
    public static VacuumDistillRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (VacuumDistillRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.VACUUM_DISTILL.get())) {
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
        return ModRecipeTypes.VACUUM_DISTILL_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.VACUUM_DISTILL.get();
    }

    public static class Serializer implements RecipeSerializer<VacuumDistillRecipe> {
        @Override
        public VacuumDistillRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown vacuum-distill input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 100);
            int energy = GsonHelper.getAsInt(json, "energy", 10_000);
            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            List<FluidStack> outputs = new ArrayList<>(array.size());
            for (JsonElement element : array) {
                JsonObject output = element.getAsJsonObject();
                Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException("Unknown vacuum-distill output fluid in " + id);
                }
                outputs.add(new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1)));
            }
            if (outputs.size() != 4) {
                throw new com.google.gson.JsonSyntaxException(
                    "Vacuum-distill recipe " + id + " must have exactly 4 outputs");
            }
            return new VacuumDistillRecipe(id, input, inputAmount, energy, outputs);
        }

        @Override
        public VacuumDistillRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            int energy = buf.readVarInt();
            int count = buf.readVarInt();
            List<FluidStack> outputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                outputs.add(new FluidStack(fluid, buf.readVarInt()));
            }
            return new VacuumDistillRecipe(id, input, inputAmount, energy, outputs);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, VacuumDistillRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            buf.writeVarInt(recipe.energy);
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
