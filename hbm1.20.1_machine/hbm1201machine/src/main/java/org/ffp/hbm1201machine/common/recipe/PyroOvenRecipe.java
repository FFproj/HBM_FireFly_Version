package org.ffp.hbm1201machine.common.recipe;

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

/**
 * Data-driven pyrolysis-oven recipe (old {@code PyroOvenRecipes}): optional input fluid + optional
 * input item, optional output fluid + optional output item, and a duration. The old machine's
 * "recipe without an input item requires an empty item slot" rule is enforced by the behaviour.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:pyrooven",
 *   "input_fluid":  { "fluid": "hbm1201resource:heavyoil", "amount": 500 },
 *   "input_item":   { "ingredient": { "item": "minecraft:coal" }, "count": 1 },
 *   "output_fluid": { "fluid": "hbm1201resource:coalgas", "amount": 1000 },
 *   "output_item":  { "item": "hbm1201resource:coke_coal", "count": 1 },
 *   "duration": 50
 * }
 * </pre>
 */
public class PyroOvenRecipe implements Recipe<SimpleContainer> {

    public record IngredientSpec(Ingredient ingredient, int count) {}

    public record FluidSpec(Fluid fluid, int amount) {}

    private final ResourceLocation id;
    @Nullable private final FluidSpec inputFluid;
    @Nullable private final IngredientSpec inputItem;
    @Nullable private final FluidSpec outputFluid;
    @Nullable private final ItemStack outputItem;
    private final int duration;

    public PyroOvenRecipe(ResourceLocation id, @Nullable FluidSpec inputFluid,
                          @Nullable IngredientSpec inputItem, @Nullable FluidSpec outputFluid,
                          @Nullable ItemStack outputItem, int duration) {
        this.id = id;
        this.inputFluid = inputFluid;
        this.inputItem = inputItem;
        this.outputFluid = outputFluid;
        this.outputItem = outputItem;
        this.duration = duration;
    }

    @Nullable public FluidSpec inputFluid() { return inputFluid; }
    @Nullable public IngredientSpec inputItem() { return inputItem; }
    @Nullable public FluidSpec outputFluid() { return outputFluid; }
    @Nullable public ItemStack outputItem() { return outputItem == null ? null : outputItem.copy(); }
    public int duration() { return duration; }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() >= 1
            && (inputItem == null || inputItem.ingredient().test(container.getItem(0)));
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return outputItem == null ? ItemStack.EMPTY : outputItem.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return outputItem == null ? ItemStack.EMPTY : outputItem.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.PYROOVEN_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.PYROOVEN.get();
    }

    public static class Serializer implements RecipeSerializer<PyroOvenRecipe> {

        @Override
        public PyroOvenRecipe fromJson(ResourceLocation id, JsonObject json) {
            FluidSpec inputFluid = readFluid(json, "input_fluid");
            IngredientSpec inputItem = null;
            if (json.has("input_item")) {
                JsonObject object = GsonHelper.getAsJsonObject(json, "input_item");
                inputItem = new IngredientSpec(Ingredient.fromJson(object.get("ingredient")),
                    GsonHelper.getAsInt(object, "count", 1));
            }
            FluidSpec outputFluid = readFluid(json, "output_fluid");
            ItemStack outputItem = json.has("output_item")
                ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output_item"))
                : null;
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            return new PyroOvenRecipe(id, inputFluid, inputItem, outputFluid, outputItem, duration);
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
        public PyroOvenRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            FluidSpec inputFluid = readFluid(buf);
            IngredientSpec inputItem = buf.readBoolean()
                ? new IngredientSpec(Ingredient.fromNetwork(buf), buf.readVarInt()) : null;
            FluidSpec outputFluid = readFluid(buf);
            ItemStack outputItem = buf.readItem();
            int duration = buf.readVarInt();
            return new PyroOvenRecipe(id, inputFluid, inputItem, outputFluid,
                outputItem.isEmpty() ? null : outputItem, duration);
        }

        @Nullable
        private static FluidSpec readFluid(FriendlyByteBuf buf) {
            if (!buf.readBoolean()) return null;
            Fluid fluid = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            return new FluidSpec(fluid, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PyroOvenRecipe recipe) {
            writeFluid(buf, recipe.inputFluid);
            if (recipe.inputItem == null) {
                buf.writeBoolean(false);
            } else {
                buf.writeBoolean(true);
                recipe.inputItem.ingredient().toNetwork(buf);
                buf.writeVarInt(recipe.inputItem.count());
            }
            writeFluid(buf, recipe.outputFluid);
            buf.writeItem(recipe.outputItem == null ? ItemStack.EMPTY : recipe.outputItem);
            buf.writeVarInt(recipe.duration);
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
