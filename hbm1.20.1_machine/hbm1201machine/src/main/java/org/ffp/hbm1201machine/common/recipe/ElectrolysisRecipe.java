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
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven electrolyser fluid recipe, ported from {@code ElectrolyserFluidRecipes}: a quantity of
 * input fluid yields up to two output fluids and optional solid byproducts after a fixed duration.
 */
public class ElectrolysisRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid inputFluid;
    private final int inputAmount;
    private final FluidStack output1;
    private final FluidStack output2;
    private final List<ItemStack> byproducts;
    private final int duration;

    public ElectrolysisRecipe(ResourceLocation id, Fluid inputFluid, int inputAmount,
                              FluidStack output1, FluidStack output2,
                              List<ItemStack> byproducts, int duration) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputAmount = inputAmount;
        this.output1 = output1;
        this.output2 = output2;
        this.byproducts = List.copyOf(byproducts);
        this.duration = Math.max(1, duration);
    }

    public Fluid inputFluid() { return inputFluid; }
    public int inputAmount() { return inputAmount; }
    public FluidStack output1() { return output1; }
    public FluidStack output2() { return output2; }
    public List<ItemStack> byproducts() { return byproducts; }
    public int duration() { return duration; }

    @Nullable
    public static ElectrolysisRecipe find(Level level, @Nullable Fluid fluid) {
        if (fluid == null) return null;
        for (ElectrolysisRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.ELECTROLYSIS.get())) {
            if (recipe.inputFluid == fluid) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.ELECTROLYSIS_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.ELECTROLYSIS.get(); }

    public static class Serializer implements RecipeSerializer<ElectrolysisRecipe> {
        @Override
        public ElectrolysisRecipe fromJson(ResourceLocation id, JsonObject json) {
            Fluid input = fluid(GsonHelper.getAsString(json, "input"));
            if (input == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown electrolysis input fluid in " + id);
            }
            int inputAmount = GsonHelper.getAsInt(json, "inputAmount", 1);
            FluidStack output1 = readOutput(id, json, "output1");
            FluidStack output2 = readOutput(id, json, "output2");
            List<ItemStack> byproducts = new ArrayList<>();
            if (json.has("byproducts")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "byproducts");
                for (JsonElement element : array) {
                    JsonObject o = element.getAsJsonObject();
                    ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(o, "item"));
                    var item = itemId == null ? null : ForgeRegistries.ITEMS.getValue(itemId);
                    if (item == null) {
                        throw new com.google.gson.JsonSyntaxException("Unknown electrolysis byproduct item in " + id);
                    }
                    byproducts.add(new ItemStack(item, GsonHelper.getAsInt(o, "count", 1)));
                }
            }
            int duration = GsonHelper.getAsInt(json, "duration", 20);
            return new ElectrolysisRecipe(id, input, inputAmount, output1, output2, byproducts, duration);
        }

        private static FluidStack readOutput(ResourceLocation id, JsonObject json, String key) {
            if (!json.has(key)) return FluidStack.EMPTY;
            JsonObject output = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(output, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown " + key + " fluid in electrolysis recipe " + id);
            }
            return new FluidStack(fluid, GsonHelper.getAsInt(output, "amount", 1));
        }

        @Override
        public ElectrolysisRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid input = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int inputAmount = buf.readVarInt();
            FluidStack output1 = FluidStack.readFromPacket(buf);
            FluidStack output2 = FluidStack.readFromPacket(buf);
            int count = buf.readVarInt();
            List<ItemStack> byproducts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) byproducts.add(buf.readItem());
            int duration = buf.readVarInt();
            return new ElectrolysisRecipe(id, input, inputAmount, output1, output2, byproducts, duration);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ElectrolysisRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.inputFluid));
            buf.writeVarInt(recipe.inputAmount);
            recipe.output1.writeToPacket(buf);
            recipe.output2.writeToPacket(buf);
            buf.writeVarInt(recipe.byproducts.size());
            for (ItemStack stack : recipe.byproducts) buf.writeItem(stack);
            buf.writeVarInt(recipe.duration);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key == null) return null;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(key);
            // FLUIDS is a defaulted registry: an unknown id resolves to EMPTY instead of null.
            // Treat that as missing so a typo fails recipe load loudly instead of silently
            // registering an uncraftable recipe.
            return fluid == null || fluid == Fluids.EMPTY ? null : fluid;
        }
    }
}
