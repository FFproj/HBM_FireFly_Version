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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven precision-assembly recipe (old {@code PrecAssRecipes}). Inputs are slot-specific:
 * entry {@code i} occupies machine input slot {@code 4+i}; outputs likewise (slots 13+i).
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:precass",
 *   "inputs":  [ { "ingredient": { "item": "hbm1201resource:circuit_silicon" }, "count": 1 } ],
 *   "fluid_input":  { "fluid": "hbm1201resource:perfluoromethyl", "amount": 500 }, // optional
 *   "outputs": [ { "item": "hbm1201resource:circuit_chip", "count": 1 } ],
 *   "fluid_output": { "fluid": "...", "amount": 100 },                            // optional
 *   "duration": 100,
 *   "power": 200
 * }
 * </pre>
 */
public class PrecAssRecipe implements Recipe<SimpleContainer> {

    public record IngredientSpec(Ingredient ingredient, int count) {}

    public record FluidSpec(Fluid fluid, int amount) {}

    private final ResourceLocation id;
    private final List<IngredientSpec> inputs;
    private final List<ItemStack> outputs;
    @Nullable private final FluidSpec fluidInput;
    @Nullable private final FluidSpec fluidOutput;
    private final int duration;
    private final long power;

    public PrecAssRecipe(ResourceLocation id, List<IngredientSpec> inputs,
                         List<ItemStack> outputs, @Nullable FluidSpec fluidInput,
                         @Nullable FluidSpec fluidOutput, int duration, long power) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.outputs = List.copyOf(outputs);
        this.fluidInput = fluidInput;
        this.fluidOutput = fluidOutput;
        this.duration = duration;
        this.power = power;
    }

    public List<IngredientSpec> inputs() {
        return inputs;
    }

    /** Fresh copies, one per output slot. */
    public List<ItemStack> outputs() {
        List<ItemStack> copies = new ArrayList<>(outputs.size());
        for (ItemStack stack : outputs) copies.add(stack.copy());
        return copies;
    }

    @Nullable public FluidSpec fluidInput() { return fluidInput; }
    @Nullable public FluidSpec fluidOutput() { return fluidOutput; }
    public int duration() { return duration; }
    public long power() { return power; }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        if (container.getContainerSize() < inputs.size()) return false;
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = container.getItem(i);
            IngredientSpec spec = inputs.get(i);
            if (stack.isEmpty() || !spec.ingredient().test(stack)
                || stack.getCount() < spec.count()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.PRECASS_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.PRECASS.get();
    }

    public static class Serializer implements RecipeSerializer<PrecAssRecipe> {

        @Override
        public PrecAssRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<IngredientSpec> inputs = new ArrayList<>();
            JsonArray inArray = GsonHelper.getAsJsonArray(json, "inputs");
            for (JsonElement element : inArray) {
                JsonObject object = element.getAsJsonObject();
                inputs.add(new IngredientSpec(Ingredient.fromJson(object.get("ingredient")),
                    GsonHelper.getAsInt(object, "count", 1)));
            }
            List<ItemStack> outputs = new ArrayList<>();
            JsonArray outArray = GsonHelper.getAsJsonArray(json, "outputs");
            for (JsonElement element : outArray) {
                outputs.add(ShapedRecipe.itemStackFromJson(element.getAsJsonObject()));
            }
            FluidSpec fluidInput = readFluid(json, "fluid_input");
            FluidSpec fluidOutput = readFluid(json, "fluid_output");
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long power = GsonHelper.getAsLong(json, "power", 100L);
            return new PrecAssRecipe(id, inputs, outputs, fluidInput, fluidOutput, duration, power);
        }

        @Nullable
        private static FluidSpec readFluid(JsonObject json, String key) {
            if (!json.has(key)) return null;
            JsonObject object = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(
                new ResourceLocation(GsonHelper.getAsString(object, "fluid")));
            if (fluid == null) return null;
            return new FluidSpec(fluid, GsonHelper.getAsInt(object, "amount", 1_000));
        }

        @Override
        public PrecAssRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int inCount = buf.readVarInt();
            List<IngredientSpec> inputs = new ArrayList<>(inCount);
            for (int i = 0; i < inCount; i++) {
                inputs.add(new IngredientSpec(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            int outCount = buf.readVarInt();
            List<ItemStack> outputs = new ArrayList<>(outCount);
            for (int i = 0; i < outCount; i++) outputs.add(buf.readItem());
            FluidSpec fluidInput = readFluid(buf);
            FluidSpec fluidOutput = readFluid(buf);
            int duration = buf.readVarInt();
            long power = buf.readVarLong();
            return new PrecAssRecipe(id, inputs, outputs, fluidInput, fluidOutput, duration, power);
        }

        @Nullable
        private static FluidSpec readFluid(FriendlyByteBuf buf) {
            if (!buf.readBoolean()) return null;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            return new FluidSpec(fluid, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PrecAssRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            for (IngredientSpec spec : recipe.inputs) {
                spec.ingredient().toNetwork(buf);
                buf.writeVarInt(spec.count());
            }
            buf.writeVarInt(recipe.outputs.size());
            for (ItemStack output : recipe.outputs) buf.writeItem(output);
            writeFluid(buf, recipe.fluidInput);
            writeFluid(buf, recipe.fluidOutput);
            buf.writeVarInt(recipe.duration);
            buf.writeVarLong(recipe.power);
        }

        private static void writeFluid(FriendlyByteBuf buf, @Nullable FluidSpec spec) {
            if (spec == null) {
                buf.writeBoolean(false);
                return;
            }
            buf.writeBoolean(true);
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(spec.fluid()));
            buf.writeVarInt(spec.amount());
        }
    }
}
