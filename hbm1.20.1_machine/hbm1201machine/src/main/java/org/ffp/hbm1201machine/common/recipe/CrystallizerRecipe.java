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
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;

/**
 * Data-driven crystallizer recipe (old {@code CrystallizerRecipes}): one item input plus an
 * optional acid, one crystal output. {@code productivity} is the per-EFFECT-level chance to
 * process without consuming the input item.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:crystallizer",
 *   "input": { "tag": "forge:ores/uranium" },
 *   "fluid": { "id": "sulfuric_acid", "amount": 250 },
 *   "result": { "item": "hbm1201resource:crystal_uranium", "count": 1 },
 *   "duration": 600,
 *   "productivity": 0.05
 * }
 * </pre>
 */
public class CrystallizerRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient input;
    private final int inputCount;
    private final String fluidId;
    private final int fluidAmount;
    private final ItemStack result;
    private final int duration;
    private final float productivity;

    public CrystallizerRecipe(ResourceLocation id, Ingredient input, String fluidId, int fluidAmount,
                              ItemStack result, int duration, float productivity) {
        this(id, input, 1, fluidId, fluidAmount, result, duration, productivity);
    }

    public CrystallizerRecipe(ResourceLocation id, Ingredient input, int inputCount,
                              String fluidId, int fluidAmount, ItemStack result, int duration,
                              float productivity) {
        this.id = id;
        this.input = input;
        this.inputCount = Math.max(1, inputCount);
        this.fluidId = fluidId == null ? "" : fluidId;
        this.fluidAmount = Math.max(0, fluidAmount);
        this.result = result;
        this.duration = Math.max(1, duration);
        this.productivity = Math.max(0.0F, productivity);
    }

    public Ingredient input() { return input; }
    public int inputCount() { return inputCount; }
    public String fluidId() { return fluidId; }
    public int fluidAmount() { return fluidAmount; }
    public ItemStack result() { return result.copy(); }
    public int duration() { return duration; }
    public float productivity() { return productivity; }

    public boolean matchesStack(ItemStack stack) {
        return !stack.isEmpty() && stack.getCount() >= inputCount && input.test(stack);
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() > 0 && matchesStack(container.getItem(0));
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
    public ResourceLocation getId() { return id; }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.CRYSTALLIZER_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CRYSTALLIZER.get();
    }

    public static class Serializer implements RecipeSerializer<CrystallizerRecipe> {

        @Override
        public CrystallizerRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject inputObject = GsonHelper.getAsJsonObject(json, "input");
            Ingredient input = Ingredient.fromJson(inputObject);
            int inputCount = Math.max(1, GsonHelper.getAsInt(inputObject, "count", 1));
            String fluidId = "";
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluid = GsonHelper.getAsJsonObject(json, "fluid");
                fluidId = GsonHelper.getAsString(fluid, "id");
                fluidAmount = GsonHelper.getAsInt(fluid, "amount");
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(
                GsonHelper.getAsJsonObject(json, "result"));
            int duration = GsonHelper.getAsInt(json, "duration", 600);
            float productivity = GsonHelper.getAsFloat(json, "productivity", 0.0F);
            return new CrystallizerRecipe(id, input, inputCount, fluidId, fluidAmount, result,
                duration, productivity);
        }

        @Override
        public CrystallizerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            int inputCount = buf.readVarInt();
            String fluidId = buf.readUtf();
            int fluidAmount = buf.readVarInt();
            ItemStack result = buf.readItem();
            int duration = buf.readVarInt();
            float productivity = buf.readFloat();
            return new CrystallizerRecipe(id, input, inputCount, fluidId, fluidAmount, result,
                duration, productivity);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CrystallizerRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeVarInt(recipe.inputCount);
            buf.writeUtf(recipe.fluidId);
            buf.writeVarInt(recipe.fluidAmount);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.duration);
            buf.writeFloat(recipe.productivity);
        }
    }
}
