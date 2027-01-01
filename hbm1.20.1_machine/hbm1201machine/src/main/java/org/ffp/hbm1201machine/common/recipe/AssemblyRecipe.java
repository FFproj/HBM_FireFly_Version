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
 * Data-driven assembly-machine recipe (old {@code GenericRecipe} in {@code AssemblyMachineRecipes}).
 * Up to 12 position-specific item inputs, an optional input/output fluid, one item result, and the
 * old duration/power pair (ticks and FE per tick).
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:assembly_machine",
 *   "inputs": [ { "ingredient": { "tag": "forge:ingots/iron" }, "count": 1 } ],
 *   "fluid_input":  { "fluid": "hbm1201resource:lubricant", "amount": 1000 },  // optional
 *   "fluid_output": { "fluid": "hbm1201resource:steam",     "amount": 1000 },  // optional
 *   "result": { "item": "hbm1201resource:plate_iron" },
 *   "duration": 60,
 *   "power": 100
 * }
 * </pre>
 *
 * <p>Inputs are order-independent (the old {@code ModuleMachineBase.hasInput} was slot-specific;
 * this follows the arc welder instead): each ingredient needs its count somewhere in the grid and
 * may be split across slots. See {@link #takeCounts(List)}.
 */
public class AssemblyRecipe implements Recipe<SimpleContainer> {

    public record IngredientSpec(Ingredient ingredient, int count) {}

    public record FluidSpec(Fluid fluid, int amount) {}

    private final ResourceLocation id;
    private final List<IngredientSpec> inputs;
    @Nullable private final FluidSpec fluidInput;
    @Nullable private final FluidSpec fluidOutput;
    private final ItemStack result;
    private final int duration;
    private final long power;

    public AssemblyRecipe(ResourceLocation id, List<IngredientSpec> inputs,
                          @Nullable FluidSpec fluidInput, @Nullable FluidSpec fluidOutput,
                          ItemStack result, int duration, long power) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.fluidInput = fluidInput;
        this.fluidOutput = fluidOutput;
        this.result = result;
        this.duration = duration;
        this.power = power;
    }

    public List<IngredientSpec> inputs() {
        return inputs;
    }

    @Nullable
    public FluidSpec fluidInput() {
        return fluidInput;
    }

    @Nullable
    public FluidSpec fluidOutput() {
        return fluidOutput;
    }

    public ItemStack output() {
        return result.copy();
    }

    public int duration() {
        return duration;
    }

    public long power() {
        return power;
    }

    /**
     * Order-independent match over the input slots: each ingredient needs its full count somewhere
     * in the grid, and one ingredient's count may be split across several slots. Unrelated slots
     * are ignored. This is deliberate UX deviation from the old position-specific
     * {@code ModuleMachineBase.hasInput}, matching the arc welder's behaviour.
     */
    public boolean matchesInputs(List<ItemStack> slots) {
        return takeCounts(slots) != null;
    }

    /**
     * Per-slot consumed counts for a match, or {@code null} when the input grid cannot satisfy the
     * recipe. Shared by matching and consumption so both use the same allocation.
     */
    public int @Nullable [] takeCounts(List<ItemStack> slots) {
        int[] taken = new int[slots.size()];
        for (IngredientSpec spec : inputs) {
            int remaining = spec.count();
            for (int i = 0; i < slots.size() && remaining > 0; i++) {
                ItemStack stack = slots.get(i);
                if (stack.isEmpty() || !spec.ingredient().test(stack)) continue;
                int available = stack.getCount() - taken[i];
                if (available <= 0) continue;
                int take = Math.min(remaining, available);
                taken[i] += take;
                remaining -= take;
            }
            if (remaining > 0) return null;
        }
        return taken;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        List<ItemStack> slots = new ArrayList<>(container.getContainerSize());
        for (int i = 0; i < container.getContainerSize(); i++) slots.add(container.getItem(i));
        return matchesInputs(slots);
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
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
        return ModRecipeTypes.ASSEMBLY_MACHINE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ASSEMBLY_MACHINE.get();
    }

    public static List<AssemblyRecipe> findAll(Level level) {
        return new ArrayList<>(level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ASSEMBLY_MACHINE.get()));
    }

    public static class Serializer implements RecipeSerializer<AssemblyRecipe> {

        @Override
        public AssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<IngredientSpec> inputs = new ArrayList<>();
            JsonArray array = GsonHelper.getAsJsonArray(json, "inputs");
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                Ingredient ingredient = Ingredient.fromJson(object.get("ingredient"));
                int count = GsonHelper.getAsInt(object, "count", 1);
                inputs.add(new IngredientSpec(ingredient, count));
            }
            FluidSpec fluidInput = readFluid(json, "fluid_input");
            FluidSpec fluidOutput = readFluid(json, "fluid_output");
            ItemStack result = ShapedRecipe.itemStackFromJson(
                GsonHelper.getAsJsonObject(json, "result"));
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long power = GsonHelper.getAsLong(json, "power", 100L);
            return new AssemblyRecipe(id, inputs, fluidInput, fluidOutput, result, duration, power);
        }

        @Nullable
        private static FluidSpec readFluid(JsonObject json, String key) {
            if (!json.has(key)) return null;
            JsonObject object = GsonHelper.getAsJsonObject(json, key);
            ResourceLocation fluidId = new ResourceLocation(GsonHelper.getAsString(object, "fluid"));
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(fluidId);
            if (fluid == null) return null;
            return new FluidSpec(fluid, GsonHelper.getAsInt(object, "amount", 1_000));
        }

        @Override
        public AssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<IngredientSpec> inputs = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                inputs.add(new IngredientSpec(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            FluidSpec fluidInput = readFluid(buf);
            FluidSpec fluidOutput = readFluid(buf);
            ItemStack result = buf.readItem();
            int duration = buf.readVarInt();
            long power = buf.readVarLong();
            return new AssemblyRecipe(id, inputs, fluidInput, fluidOutput, result, duration, power);
        }

        @Nullable
        private static FluidSpec readFluid(FriendlyByteBuf buf) {
            if (!buf.readBoolean()) return null;
            return new FluidSpec(ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation()),
                buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AssemblyRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            for (IngredientSpec spec : recipe.inputs) {
                spec.ingredient().toNetwork(buf);
                buf.writeVarInt(spec.count());
            }
            writeFluid(buf, recipe.fluidInput);
            writeFluid(buf, recipe.fluidOutput);
            buf.writeItem(recipe.result);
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
