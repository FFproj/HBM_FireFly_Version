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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Data-driven chemical plant recipe (old {@code GenericRecipe} in {@code ChemicalPlantRecipes}).
 * Up to three item inputs, three fluid inputs, three item outputs and three fluid outputs; the
 * tank/input index is the position in the array. Item inputs are {@link Ingredient}s with a
 * separate count so one JSON entry can accept several legacy ore-dictionary candidates.
 */
public class ChemicalPlantRecipe implements Recipe<SimpleContainer> {

    public static final int MAX_ITEMS = 3;
    public static final int MAX_FLUIDS = 3;

    private final ResourceLocation id;
    private final List<Ingredient> itemInputs;
    private final List<Integer> itemInputCounts;
    private final List<FluidStack> fluidInputs;
    private final List<ItemStack> itemOutputs;
    private final List<FluidStack> fluidOutputs;
    private final int duration;
    private final long power;

    public ChemicalPlantRecipe(ResourceLocation id, List<Ingredient> itemInputs,
                               List<Integer> itemInputCounts, List<FluidStack> fluidInputs,
                               List<ItemStack> itemOutputs, List<FluidStack> fluidOutputs,
                               int duration, long power) {
        this.id = id;
        this.itemInputs = List.copyOf(itemInputs);
        this.itemInputCounts = List.copyOf(itemInputCounts);
        this.fluidInputs = List.copyOf(fluidInputs);
        this.itemOutputs = List.copyOf(itemOutputs);
        this.fluidOutputs = List.copyOf(fluidOutputs);
        this.duration = Math.max(1, duration);
        this.power = Math.max(0, power);
    }

    public List<Ingredient> itemInputs() { return itemInputs; }
    public List<Integer> itemInputCounts() { return itemInputCounts; }
    public List<FluidStack> fluidInputs() { return fluidInputs; }
    public List<ItemStack> itemOutputs() { return itemOutputs; }
    public List<FluidStack> fluidOutputs() { return fluidOutputs; }
    public int duration() { return duration; }
    public long power() { return power; }

    public static List<ChemicalPlantRecipe> findAll(Level level) {
        List<ChemicalPlantRecipe> result = new ArrayList<>(level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.CHEMICAL_PLANT.get()));
        result.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        return result;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return primaryOutput(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return primaryOutput(); }

    /** First item output, for recipe lookup/dev tools; fluid-only recipes report empty. */
    private ItemStack primaryOutput() {
        return itemOutputs.isEmpty() ? ItemStack.EMPTY : itemOutputs.get(0).copy();
    }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.CHEMICAL_PLANT_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.CHEMICAL_PLANT.get(); }

    public static class Serializer implements RecipeSerializer<ChemicalPlantRecipe> {
        @Override
        public ChemicalPlantRecipe fromJson(ResourceLocation id, JsonObject json) {
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long power = GsonHelper.getAsLong(json, "power", 100L);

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
                                "chemical plant item input without ingredient/item/items in " + id);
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
                    if (itemOutputs.size() >= MAX_ITEMS) break;
                    JsonObject entry = element.getAsJsonObject();
                    Item item = item(GsonHelper.getAsString(entry, "item"));
                    int count = Math.max(1, GsonHelper.getAsInt(entry, "count", 1));
                    itemOutputs.add(new ItemStack(item, count));
                }
            }
            List<FluidStack> fluidOutputs = readFluids(json, "fluid_outputs", id);
            return new ChemicalPlantRecipe(id, itemInputs, itemCounts, fluidInputs, itemOutputs,
                fluidOutputs, duration, power);
        }

        private static List<FluidStack> readFluids(JsonObject json, String key, ResourceLocation id) {
            List<FluidStack> result = new ArrayList<>();
            if (!json.has(key)) return result;
            for (JsonElement element : GsonHelper.getAsJsonArray(json, key)) {
                if (result.size() >= MAX_FLUIDS) break;
                JsonObject entry = element.getAsJsonObject();
                Fluid fluid = fluid(GsonHelper.getAsString(entry, "fluid"));
                if (fluid == null) {
                    throw new com.google.gson.JsonSyntaxException(
                        "Unknown chemical plant fluid in " + id);
                }
                result.add(new FluidStack(fluid, Math.max(1, GsonHelper.getAsInt(entry, "amount", 1))));
            }
            return result;
        }

        @Override
        public ChemicalPlantRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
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
            int fluidOut = buf.readVarInt();
            List<FluidStack> fluidOutputs = new ArrayList<>(fluidOut);
            for (int i = 0; i < fluidOut; i++) fluidOutputs.add(buf.readFluidStack());
            return new ChemicalPlantRecipe(id, itemInputs, counts, fluidInputs, itemOutputs,
                fluidOutputs, duration, power);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ChemicalPlantRecipe recipe) {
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
            buf.writeVarInt(recipe.fluidOutputs.size());
            for (FluidStack stack : recipe.fluidOutputs) buf.writeFluidStack(stack);
        }

        private static Item item(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
            if (item == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown item " + id);
            }
            return item;
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
