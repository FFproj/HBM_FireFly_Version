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
 * Data-driven arc-welder recipe (old {@code ArcWelderRecipes.ArcWelderRecipe}): up to three
 * order-insensitive item inputs with per-ingredient stack counts, an optional fluid, one output,
 * and the old duration/consumption pair (ticks and FE per tick).
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:arc_welder",
 *   "inputs": [ { "ingredient": { "item": "hbm1201resource:plate_steel" }, "count": 2 } ],
 *   "fluid": { "fluid": "hbm1201resource:oxygen", "amount": 1000 },   // optional
 *   "result": { "item": "hbm1201resource:plate_welded_steel" },
 *   "duration": 100,
 *   "consumption": 500
 * }
 * </pre>
 */
public class ArcWelderRecipe implements Recipe<SimpleContainer> {

    public record IngredientSpec(Ingredient ingredient, int count) {}

    private final ResourceLocation id;
    private final List<IngredientSpec> inputs;
    @Nullable
    private final FluidStackSpec fluid;
    private final ItemStack result;
    private final int duration;
    private final long consumption;

    public record FluidStackSpec(Fluid fluid, int amount) {}

    public ArcWelderRecipe(ResourceLocation id, List<IngredientSpec> inputs,
                           @Nullable FluidStackSpec fluid, ItemStack result,
                           int duration, long consumption) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.fluid = fluid;
        this.result = result;
        this.duration = duration;
        this.consumption = consumption;
    }

    public List<IngredientSpec> inputs() {
        return inputs;
    }

    @Nullable
    public FluidStackSpec fluid() {
        return fluid;
    }

    public ItemStack output() {
        return result.copy();
    }

    public int duration() {
        return duration;
    }

    public long consumption() {
        return consumption;
    }

    /**
     * Order-insensitive match of the three input slots. Counts may be split across slots (1+1 of
     * a 2-count ingredient matches) and stacks larger than the requirement are accepted; each
     * ingredient still needs its full count across the slots not already taken by an earlier one.
     */
    public boolean matchesInputs(List<ItemStack> slots) {
        return takeCounts(slots) != null;
    }

    /**
     * Consumed counts per slot for a match, or {@code null} when the inputs cannot satisfy the
     * recipe. Shared by matching and by the behaviour's consume step so both use the same layout.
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
        return ModRecipeTypes.ARC_WELDER_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ARC_WELDER.get();
    }

    public static class Serializer implements RecipeSerializer<ArcWelderRecipe> {

        @Override
        public ArcWelderRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<IngredientSpec> inputs = new ArrayList<>();
            JsonArray array = GsonHelper.getAsJsonArray(json, "inputs");
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                Ingredient ingredient = Ingredient.fromJson(object.get("ingredient"));
                int count = GsonHelper.getAsInt(object, "count", 1);
                inputs.add(new IngredientSpec(ingredient, count));
            }
            FluidStackSpec fluid = null;
            if (json.has("fluid")) {
                JsonObject object = GsonHelper.getAsJsonObject(json, "fluid");
                ResourceLocation fluidId = new ResourceLocation(GsonHelper.getAsString(object, "fluid"));
                Fluid type = ForgeRegistries.FLUIDS.getValue(fluidId);
                if (type != null) {
                    fluid = new FluidStackSpec(type, GsonHelper.getAsInt(object, "amount", 1_000));
                }
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long consumption = GsonHelper.getAsLong(json, "consumption", 100L);
            org.ffp.hbm1201machine.Hbm1201machine.LOGGER.info(
                "Loaded arc welder recipe {} ({} inputs, result={})",
                id, inputs.size(), result.getItem());
            return new ArcWelderRecipe(id, inputs, fluid, result, duration, consumption);
        }

        @Override
        public ArcWelderRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<IngredientSpec> inputs = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                inputs.add(new IngredientSpec(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            FluidStackSpec fluid = null;
            if (buf.readBoolean()) {
                Fluid type = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                fluid = new FluidStackSpec(type, buf.readVarInt());
            }
            ItemStack result = buf.readItem();
            int duration = buf.readVarInt();
            long consumption = buf.readVarLong();
            return new ArcWelderRecipe(id, inputs, fluid, result, duration, consumption);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ArcWelderRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            for (IngredientSpec spec : recipe.inputs) {
                spec.ingredient().toNetwork(buf);
                buf.writeVarInt(spec.count());
            }
            if (recipe.fluid == null) {
                buf.writeBoolean(false);
            } else {
                buf.writeBoolean(true);
                buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.fluid.fluid()));
                buf.writeVarInt(recipe.fluid.amount());
            }
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.duration);
            buf.writeVarLong(recipe.consumption);
        }
    }
}
