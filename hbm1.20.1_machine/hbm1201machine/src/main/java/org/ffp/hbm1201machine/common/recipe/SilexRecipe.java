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
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Laser isotope separation recipe (old {@code SILEXRecipes.SILEXRecipe}).
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:silex",
 *   "input": { "item": "hbm1201resource:ingot_uranium" },
 *   "fluid_produced": 900,
 *   "fluid_consumed": 100,
 *   "laser": "VISIBLE",
 *   "outputs": [
 *     { "item": "hbm1201resource:nugget_u235", "count": 1, "weight": 1 },
 *     { "item": "hbm1201resource:nugget_u238", "count": 1, "weight": 11 }
 *   ]
 * }
 * </pre>
 *
 * <p>{@code fluid_produced} is the peroxide loaded into the internal buffer when the item is
 * inserted; {@code fluid_consumed} is drained per produced output. Outputs are weighted
 * (deterministic round-robin via {@code recipeIndex += 137}, like the old machine). A recipe may
 * declare {@code "fluid_input": "uf6"} instead of an item input; the tank fluid is then converted
 * directly into the internal buffer.
 */
public class SilexRecipe implements Recipe<SimpleContainer> {

    /** One weighted output. */
    public record Output(ItemStack stack, int weight) {}

    private final ResourceLocation id;
    private final Ingredient input;
    private final String fluidInput;
    private final int fluidProduced;
    private final int fluidConsumed;
    private final FelCrystalItem.Wavelength laser;
    private final List<Output> outputs;
    private final int totalWeight;
    /** 1091: RBMK pellet stage 0..9 this row requires, or -1 for ordinary/fluid recipes. */
    private final int pelletStage;

    public SilexRecipe(ResourceLocation id, Ingredient input, String fluidInput, int fluidProduced,
                       int fluidConsumed, FelCrystalItem.Wavelength laser, List<Output> outputs) {
        this(id, input, fluidInput, fluidProduced, fluidConsumed, laser, outputs, -1);
    }

    public SilexRecipe(ResourceLocation id, Ingredient input, String fluidInput, int fluidProduced,
                       int fluidConsumed, FelCrystalItem.Wavelength laser, List<Output> outputs,
                       int pelletStage) {
        this.id = id;
        this.input = input;
        this.fluidInput = fluidInput == null ? "" : fluidInput;
        this.fluidProduced = Math.max(0, fluidProduced);
        this.fluidConsumed = Math.max(0, fluidConsumed);
        this.laser = laser == null ? FelCrystalItem.Wavelength.NULL : laser;
        this.outputs = List.copyOf(outputs);
        int weight = 0;
        for (Output output : outputs) weight += Math.max(1, output.weight());
        this.totalWeight = Math.max(1, weight);
        this.pelletStage = pelletStage < 0 ? -1 : Math.min(9, pelletStage);
    }

    public Ingredient input() { return input; }
    public String fluidInput() { return fluidInput; }
    public int fluidProduced() { return fluidProduced; }
    public int fluidConsumed() { return fluidConsumed; }
    public FelCrystalItem.Wavelength laser() { return laser; }
    public List<Output> outputs() { return outputs; }
    public int totalWeight() { return totalWeight; }
    public int pelletStage() { return pelletStage; }

    /**
     * 1091: an RBMK pellet input only matches a row for its exact stage; ordinary recipes never
     * match a staged pellet (old {@code VariantStack} pellet lookup).
     */
    public boolean matchesStack(ItemStack stack) {
        if (stack.isEmpty() || !input.test(stack)) return false;
        if (org.ffp.hbm1201machine.common.item.RbmkPelletItem.isPellet(stack)) {
            if (pelletStage < 0) return false;
            return org.ffp.hbm1201machine.common.item.RbmkPelletItem.stage(stack) == pelletStage;
        }
        return pelletStage < 0;
    }

    /** Index chosen for the given recipe counter (old deterministic weighted pick). */
    public ItemStack pickOutput(int recipeIndex) {
        int index = Math.floorMod(recipeIndex, totalWeight);
        int weight = 0;
        for (Output output : outputs) {
            weight += Math.max(1, output.weight());
            if (index < weight) return output.stack().copy();
        }
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack().copy();
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() > 0 && matchesStack(container.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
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
    public ResourceLocation getId() { return id; }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.SILEX_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SILEX.get();
    }

    public static class Serializer implements RecipeSerializer<SilexRecipe> {

        @Override
        public SilexRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = json.has("input")
                ? Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"))
                : Ingredient.EMPTY;
            String fluidInput = GsonHelper.getAsString(json, "fluid_input", "");
            int produced = GsonHelper.getAsInt(json, "fluid_produced", 0);
            int consumed = GsonHelper.getAsInt(json, "fluid_consumed", 0);
            FelCrystalItem.Wavelength laser = parseLaser(
                GsonHelper.getAsString(json, "laser", "VISIBLE"));
            int pelletStage = GsonHelper.getAsInt(json, "pellet_stage", -1);
            List<Output> outputs = new ArrayList<>();
            if (json.has("outputs")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
                for (JsonElement element : array) {
                    JsonObject object = element.getAsJsonObject();
                    ItemStack stack = ShapedRecipe.itemStackFromJson(object);
                    int weight = Math.max(1, GsonHelper.getAsInt(object, "weight", 1));
                    outputs.add(new Output(stack, weight));
                }
            }
            return new SilexRecipe(id, input, fluidInput, produced, consumed, laser, outputs,
                pelletStage);
        }

        @Override
        public SilexRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            String fluidInput = buf.readUtf();
            int produced = buf.readVarInt();
            int consumed = buf.readVarInt();
            FelCrystalItem.Wavelength laser =
                FelCrystalItem.Wavelength.byOrdinal(buf.readVarInt());
            int pelletStage = buf.readVarInt() - 1;
            int count = buf.readVarInt();
            List<Output> outputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                outputs.add(new Output(buf.readItem(), buf.readVarInt()));
            }
            return new SilexRecipe(id, input, fluidInput, produced, consumed, laser, outputs,
                pelletStage);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, SilexRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeUtf(recipe.fluidInput);
            buf.writeVarInt(recipe.fluidProduced);
            buf.writeVarInt(recipe.fluidConsumed);
            buf.writeVarInt(recipe.laser.ordinal());
            buf.writeVarInt(recipe.pelletStage + 1);
            buf.writeVarInt(recipe.outputs.size());
            for (Output output : recipe.outputs) {
                buf.writeItem(output.stack());
                buf.writeVarInt(output.weight());
            }
        }

        private static FelCrystalItem.Wavelength parseLaser(String name) {
            for (FelCrystalItem.Wavelength wavelength : FelCrystalItem.Wavelength.values()) {
                if (wavelength.name().equalsIgnoreCase(name)) return wavelength;
            }
            return FelCrystalItem.Wavelength.NULL;
        }
    }
}
