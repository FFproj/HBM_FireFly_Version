package org.ffp.hbm1201machine.common.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven PUREX recipe (old {@code PUREXRecipe extends GenericRecipe}).
 *
 * <p>Up to three item inputs (position-independent, each with a count), up to three fluid
 * inputs, up to six item outputs and one fluid output. Fluid inputs are matched against any
 * input tank, so the old fixed tank index is not required.
 */
public class PurexRecipe implements Recipe<SimpleContainer> {

    public static final int MAX_ITEMS = 3;
    public static final int MAX_FLUIDS = 3;
    public static final int MAX_OUTPUTS = 6;

    private final ResourceLocation id;
    private final List<Ingredient> itemInputs;
    private final List<Integer> itemInputCounts;
    private final List<FluidStack> fluidInputs;
    private final List<ItemStack> itemOutputs;
    private final FluidStack fluidOutput;
    private final int duration;
    private final long power;

    public PurexRecipe(ResourceLocation id, List<Ingredient> itemInputs,
                       List<Integer> itemInputCounts, List<FluidStack> fluidInputs,
                       List<ItemStack> itemOutputs, FluidStack fluidOutput,
                       int duration, long power) {
        this.id = id;
        this.itemInputs = List.copyOf(itemInputs);
        this.itemInputCounts = List.copyOf(itemInputCounts);
        this.fluidInputs = List.copyOf(fluidInputs);
        this.itemOutputs = List.copyOf(itemOutputs);
        this.fluidOutput = fluidOutput == null ? FluidStack.EMPTY : fluidOutput.copy();
        this.duration = Math.max(1, duration);
        this.power = Math.max(0, power);
    }

    public List<Ingredient> itemInputs() { return itemInputs; }
    public List<Integer> itemInputCounts() { return itemInputCounts; }
    public List<FluidStack> fluidInputs() { return fluidInputs; }
    public List<ItemStack> itemOutputs() { return itemOutputs; }
    public FluidStack fluidOutput() { return fluidOutput; }
    public int duration() { return duration; }
    public long power() { return power; }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.PUREX_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.PUREX.get(); }

    public static class Serializer implements RecipeSerializer<PurexRecipe> {
        @Override
        public PurexRecipe fromJson(ResourceLocation id, JsonObject json) {
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long power = GsonHelper.getAsLong(json, "power", 1_000L);

            List<Ingredient> itemInputs = new ArrayList<>();
            List<Integer> itemCounts = new ArrayList<>();
            if (json.has("item_inputs")) {
                for (JsonElement element : GsonHelper.getAsJsonArray(json, "item_inputs")) {
                    if (itemInputs.size() >= MAX_ITEMS) break;
                    JsonObject entry = element.getAsJsonObject();
                    Ingredient ingredient;
                    if (entry.has("ingredient")) {
                        ingredient = Ingredient.fromJson(entry.get("ingredient"));
                    } else if (entry.has("tag")) {
                        ingredient = Ingredient.fromJson(entry);
                    } else {
                        List<ItemStack> candidates = new ArrayList<>();
                        JsonArray items = entry.has("items")
                            ? GsonHelper.getAsJsonArray(entry, "items")
                            : new JsonArray();
                        if (!items.isEmpty()) {
                            for (JsonElement item : items) {
                                candidates.add(new ItemStack(item(item.getAsString())));
                            }
                        } else if (entry.has("item")) {
                            candidates.add(new ItemStack(item(GsonHelper.getAsString(entry, "item"))));
                        }
                        if (candidates.isEmpty()) {
                            throw new com.google.gson.JsonSyntaxException(
                                "purex item input without ingredient/item/items in " + id);
                        }
                        ingredient = Ingredient.of(candidates.toArray(ItemStack[]::new));
                    }
                    itemInputs.add(ingredient);
                    itemCounts.add(Math.max(1, GsonHelper.getAsInt(entry, "count", 1)));
                }
            }

            List<FluidStack> fluidInputs = readFluids(json, "fluid_inputs", id);
            List<ItemStack> itemOutputs = new ArrayList<>();
            if (json.has("item_outputs")) {
                for (JsonElement element : GsonHelper.getAsJsonArray(json, "item_outputs")) {
                    if (itemOutputs.size() >= MAX_OUTPUTS) break;
                    JsonObject entry = element.getAsJsonObject();
                    Item item = item(GsonHelper.getAsString(entry, "item"));
                    int count = Math.max(1, GsonHelper.getAsInt(entry, "count", 1));
                    itemOutputs.add(new ItemStack(item, count));
                }
            }
            FluidStack fluidOutput = readFluid(json, "fluid_output", id);
            return new PurexRecipe(id, itemInputs, itemCounts, fluidInputs, itemOutputs,
                fluidOutput, duration, power);
        }

        private static List<FluidStack> readFluids(JsonObject json, String key,
                                                   ResourceLocation id) {
            List<FluidStack> result = new ArrayList<>();
            if (!json.has(key)) return result;
            for (JsonElement element : GsonHelper.getAsJsonArray(json, key)) {
                if (result.size() >= MAX_FLUIDS) break;
                JsonObject entry = element.getAsJsonObject();
                Fluid fluid = fluid(GsonHelper.getAsString(entry, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException(
                        "Unknown purex fluid in " + id);
                }
                result.add(new FluidStack(fluid,
                    Math.max(1, GsonHelper.getAsInt(entry, "amount", 1))));
            }
            return result;
        }

        private static FluidStack readFluid(JsonObject json, String key, ResourceLocation id) {
            if (!json.has(key)) return FluidStack.EMPTY;
            JsonObject entry = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(entry, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown purex fluid in " + id);
            }
            return new FluidStack(fluid, Math.max(1, GsonHelper.getAsInt(entry, "amount", 1)));
        }

        @Override
        public PurexRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int duration = buf.readVarInt();
            long power = buf.readVarLong();
            int itemIn = buf.readVarInt();
            List<Ingredient> itemInputs = new ArrayList<>(itemIn);
            List<Integer> counts = new ArrayList<>(itemIn);
            for (int i = 0; i < itemIn; i++) {
                itemInputs.add(Ingredient.fromNetwork(buf));
                counts.add(buf.readVarInt());
            }
            int fluidIn = buf.readVarInt();
            List<FluidStack> fluidInputs = new ArrayList<>(fluidIn);
            for (int i = 0; i < fluidIn; i++) fluidInputs.add(buf.readFluidStack());
            int itemOut = buf.readVarInt();
            List<ItemStack> itemOutputs = new ArrayList<>(itemOut);
            for (int i = 0; i < itemOut; i++) itemOutputs.add(buf.readItem());
            FluidStack fluidOutput = buf.readFluidStack();
            return new PurexRecipe(id, itemInputs, counts, fluidInputs, itemOutputs,
                fluidOutput, duration, power);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PurexRecipe recipe) {
            buf.writeVarInt(recipe.duration);
            buf.writeVarLong(recipe.power);
            buf.writeVarInt(recipe.itemInputs.size());
            for (int i = 0; i < recipe.itemInputs.size(); i++) {
                recipe.itemInputs.get(i).toNetwork(buf);
                buf.writeVarInt(recipe.itemInputCounts.get(i));
            }
            buf.writeVarInt(recipe.fluidInputs.size());
            for (FluidStack stack : recipe.fluidInputs) buf.writeFluidStack(stack);
            buf.writeVarInt(recipe.itemOutputs.size());
            for (ItemStack stack : recipe.itemOutputs) buf.writeItem(stack);
            buf.writeFluidStack(recipe.fluidOutput);
        }

        private static Item item(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
            if (item == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown purex item " + id);
            }
            return item;
        }

        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
