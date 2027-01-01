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
import java.util.List;

/**
 * Data-driven rock mill recipe (old {@code RockMillRecipes.INSTANCE}).
 *
 * <p>Up to three item inputs (position-independent, each with a count), one fluid input, up to
 * three deterministic item outputs, a weighted "one of" item pool and one fluid output. Old
 * {@code ChanceOutputMulti} always awarded exactly one entry from its pool, so the
 * {@code chance_outputs} array is a weighted single pick, not independent rolls.
 */
public class RockMillRecipe implements Recipe<SimpleContainer> {

    public static final int MAX_ITEMS = 3;

    public record ChanceOutput(ItemStack stack, int weight) {}

    private final ResourceLocation id;
    private final List<Ingredient> itemInputs;
    private final List<Integer> itemInputCounts;
    private final FluidStack fluidInput;
    private final List<ItemStack> itemOutputs;
    private final List<ChanceOutput> chanceOutputs;
    private final FluidStack fluidOutput;
    private final int duration;
    private final long power;

    public RockMillRecipe(ResourceLocation id, List<Ingredient> itemInputs,
                          List<Integer> itemInputCounts, FluidStack fluidInput,
                          List<ItemStack> itemOutputs, List<ChanceOutput> chanceOutputs,
                          FluidStack fluidOutput, int duration, long power) {
        this.id = id;
        this.itemInputs = List.copyOf(itemInputs);
        this.itemInputCounts = List.copyOf(itemInputCounts);
        this.fluidInput = fluidInput == null ? FluidStack.EMPTY : fluidInput.copy();
        this.itemOutputs = List.copyOf(itemOutputs);
        this.chanceOutputs = List.copyOf(chanceOutputs);
        this.fluidOutput = fluidOutput == null ? FluidStack.EMPTY : fluidOutput.copy();
        this.duration = Math.max(1, duration);
        this.power = Math.max(0, power);
    }

    public List<Ingredient> itemInputs() { return itemInputs; }
    public List<Integer> itemInputCounts() { return itemInputCounts; }
    public FluidStack fluidInput() { return fluidInput; }
    public List<ItemStack> itemOutputs() { return itemOutputs; }
    public List<ChanceOutput> chanceOutputs() { return chanceOutputs; }
    public FluidStack fluidOutput() { return fluidOutput; }
    public int duration() { return duration; }
    public long power() { return power; }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.ROCK_MILL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.ROCK_MILL.get(); }

    public static class Serializer implements RecipeSerializer<RockMillRecipe> {
        @Override
        public RockMillRecipe fromJson(ResourceLocation id, JsonObject json) {
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long power = GsonHelper.getAsLong(json, "power", 25L);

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
                                "rock mill item input without ingredient/item/items in " + id);
                        }
                        ingredient = Ingredient.of(candidates.toArray(ItemStack[]::new));
                    }
                    itemInputs.add(ingredient);
                    itemCounts.add(Math.max(1, GsonHelper.getAsInt(entry, "count", 1)));
                }
            }

            FluidStack fluidInput = readFluid(json, "fluid_input", id);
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
            List<ChanceOutput> chanceOutputs = new ArrayList<>();
            if (json.has("chance_outputs")) {
                for (JsonElement element : GsonHelper.getAsJsonArray(json, "chance_outputs")) {
                    if (chanceOutputs.size() >= MAX_ITEMS) break;
                    JsonObject entry = element.getAsJsonObject();
                    Item item = item(GsonHelper.getAsString(entry, "item"));
                    int count = Math.max(1, GsonHelper.getAsInt(entry, "count", 1));
                    int weight = Math.max(1, GsonHelper.getAsInt(entry, "weight", 1));
                    chanceOutputs.add(new ChanceOutput(new ItemStack(item, count), weight));
                }
            }
            FluidStack fluidOutput = readFluid(json, "fluid_output", id);
            return new RockMillRecipe(id, itemInputs, itemCounts, fluidInput, itemOutputs,
                chanceOutputs, fluidOutput, duration, power);
        }

        @Nullable
        private static FluidStack readFluid(JsonObject json, String key, ResourceLocation id) {
            if (!json.has(key)) return FluidStack.EMPTY;
            JsonObject entry = GsonHelper.getAsJsonObject(json, key);
            Fluid fluid = fluid(GsonHelper.getAsString(entry, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException(
                    "Unknown rock mill fluid in " + id);
            }
            return new FluidStack(fluid, Math.max(1, GsonHelper.getAsInt(entry, "amount", 1)));
        }

        @Override
        public RockMillRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int duration = buf.readVarInt();
            long power = buf.readVarLong();
            int itemIn = buf.readVarInt();
            List<Ingredient> itemInputs = new ArrayList<>(itemIn);
            List<Integer> counts = new ArrayList<>(itemIn);
            for (int i = 0; i < itemIn; i++) {
                itemInputs.add(Ingredient.fromNetwork(buf));
                counts.add(buf.readVarInt());
            }
            FluidStack fluidInput = buf.readFluidStack();
            int itemOut = buf.readVarInt();
            List<ItemStack> itemOutputs = new ArrayList<>(itemOut);
            for (int i = 0; i < itemOut; i++) itemOutputs.add(buf.readItem());
            int chanceOut = buf.readVarInt();
            List<ChanceOutput> chanceOutputs = new ArrayList<>(chanceOut);
            for (int i = 0; i < chanceOut; i++) {
                chanceOutputs.add(new ChanceOutput(buf.readItem(), buf.readVarInt()));
            }
            FluidStack fluidOutput = buf.readFluidStack();
            return new RockMillRecipe(id, itemInputs, counts, fluidInput, itemOutputs,
                chanceOutputs, fluidOutput, duration, power);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, RockMillRecipe recipe) {
            buf.writeVarInt(recipe.duration);
            buf.writeVarLong(recipe.power);
            buf.writeVarInt(recipe.itemInputs.size());
            for (int i = 0; i < recipe.itemInputs.size(); i++) {
                recipe.itemInputs.get(i).toNetwork(buf);
                buf.writeVarInt(recipe.itemInputCounts.get(i));
            }
            buf.writeFluidStack(recipe.fluidInput);
            buf.writeVarInt(recipe.itemOutputs.size());
            for (ItemStack stack : recipe.itemOutputs) buf.writeItem(stack);
            buf.writeVarInt(recipe.chanceOutputs.size());
            for (ChanceOutput output : recipe.chanceOutputs) {
                buf.writeItem(output.stack());
                buf.writeVarInt(output.weight());
            }
            buf.writeFluidStack(recipe.fluidOutput);
        }

        private static Item item(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
            if (item == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown rock mill item " + id);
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
