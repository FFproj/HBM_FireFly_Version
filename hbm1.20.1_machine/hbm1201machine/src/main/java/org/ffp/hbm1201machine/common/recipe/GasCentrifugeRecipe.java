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
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven gas-centrifuge stage (old {@code GasCentrifugeRecipes.PseudoFluidType}).
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:gas_centrifuge",
 *   "stage": "uf6",
 *   "consumed": 400,
 *   "produced": 300,
 *   "output": "LEUF6",
 *   "high_speed": false,
 *   "results": [ { "item": "hbm1201resource:nugget_u238", "count": 1 } ]
 * }
 * </pre>
 *
 * {@code stage} is the internal buffer id; the first stages are the real fluid ids
 * ({@code uf6}/{@code puf6}), further stages are free-form strings received from the machine
 * behind (LEUF6, MEUF6, HEUF6, ...). {@code output} may be empty for terminal stages.
 */
public class GasCentrifugeRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final String stage;
    private final int consumed;
    private final int produced;
    private final String output;
    private final boolean highSpeed;
    private final List<ItemStack> results;

    public GasCentrifugeRecipe(ResourceLocation id, String stage, int consumed, int produced,
                               String output, boolean highSpeed, List<ItemStack> results) {
        this.id = id;
        this.stage = stage;
        this.consumed = Math.max(0, consumed);
        this.produced = Math.max(0, produced);
        this.output = output == null ? "" : output;
        this.highSpeed = highSpeed;
        this.results = List.copyOf(results);
    }

    public String stage() { return stage; }
    public int consumed() { return consumed; }
    public int produced() { return produced; }
    public String output() { return output; }
    public boolean highSpeed() { return highSpeed; }
    public List<ItemStack> results() { return results; }

    public ItemStack result(int index) {
        return index >= 0 && index < results.size() ? results.get(index).copy() : ItemStack.EMPTY;
    }

    public int resultCount() { return results.size(); }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return false; // stage matching is by id, not by an item container
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return result(0);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) { return true; }

    @Override
    public ItemStack getResultItem(RegistryAccess access) { return result(0); }

    @Override
    public ResourceLocation getId() { return id; }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.GAS_CENTRIFUGE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.GAS_CENTRIFUGE.get();
    }

    public static class Serializer implements RecipeSerializer<GasCentrifugeRecipe> {

        @Override
        public GasCentrifugeRecipe fromJson(ResourceLocation id, JsonObject json) {
            String stage = GsonHelper.getAsString(json, "stage");
            int consumed = GsonHelper.getAsInt(json, "consumed", 0);
            int produced = GsonHelper.getAsInt(json, "produced", 0);
            String output = GsonHelper.getAsString(json, "output", "");
            boolean highSpeed = GsonHelper.getAsBoolean(json, "high_speed", false);
            JsonArray array = GsonHelper.getAsJsonArray(json, "results");
            List<ItemStack> results = new ArrayList<>();
            for (JsonElement element : array) {
                results.add(ShapedRecipe.itemStackFromJson(element.getAsJsonObject()));
            }
            return new GasCentrifugeRecipe(id, stage, consumed, produced, output, highSpeed, results);
        }

        @Override
        public GasCentrifugeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            String stage = buf.readUtf();
            int consumed = buf.readVarInt();
            int produced = buf.readVarInt();
            String output = buf.readUtf();
            boolean highSpeed = buf.readBoolean();
            int size = buf.readVarInt();
            List<ItemStack> results = new ArrayList<>(size);
            for (int i = 0; i < size; i++) results.add(buf.readItem());
            return new GasCentrifugeRecipe(id, stage, consumed, produced, output, highSpeed, results);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, GasCentrifugeRecipe recipe) {
            buf.writeUtf(recipe.stage);
            buf.writeVarInt(recipe.consumed);
            buf.writeVarInt(recipe.produced);
            buf.writeUtf(recipe.output);
            buf.writeBoolean(recipe.highSpeed);
            buf.writeVarInt(recipe.results.size());
            for (ItemStack stack : recipe.results) buf.writeItem(stack);
        }
    }
}
