package org.ffp.hbm1201machine.common.recipe;

import com.fireflytech.core.api.material.MaterialStack;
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
import org.ffp.hbm1201resource.Hbm1201resource;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven arc-furnace recipe: either a solid output ({@code result}) or molten material
 * outputs ({@code molten_outputs}), matching old {@code ArcFurnaceRecipes} solid/liquid modes.
 *
 * <pre>
 * { "type": "hbm1201machine:arc_furnace",
 *   "ingredient": { "item": "hbm1201resource:..." },
 *   "result": { "item": "...", "count": 1 },
 *   "molten_outputs": [ { "material": "iron", "amount": 360 } ],
 *   "energy": 1000, "processingTime": 400 }
 * </pre>
 */
public class ArcFurnaceRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;
    private final List<MaterialStack> moltenOutputs;
    private final int energy;
    private final int processingTime;

    public ArcFurnaceRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result,
                            int energy, int processingTime) {
        this(id, ingredient, result, List.of(), energy, processingTime);
    }

    public ArcFurnaceRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result,
                            List<MaterialStack> moltenOutputs, int energy, int processingTime) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result == null ? ItemStack.EMPTY : result;
        this.moltenOutputs = List.copyOf(moltenOutputs);
        this.energy = energy;
        this.processingTime = processingTime;
    }

    public Ingredient ingredient() {
        return ingredient;
    }

    public int energy() {
        return energy;
    }

    public int processingTime() {
        return processingTime;
    }

    public boolean hasSolidOutput() {
        return !result.isEmpty();
    }

    public boolean hasMoltenOutput() {
        return !moltenOutputs.isEmpty();
    }

    public List<MaterialStack> moltenOutputs() {
        List<MaterialStack> copy = new ArrayList<>(moltenOutputs.size());
        for (MaterialStack stack : moltenOutputs) copy.add(stack.copy());
        return copy;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return inv.getContainerSize() >= 1 && ingredient.test(inv.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer inv, RegistryAccess access) {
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
        return ModRecipeTypes.ARC_FURNACE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ARC_FURNACE.get();
    }

    public static class Serializer implements RecipeSerializer<ArcFurnaceRecipe> {
        @Override
        public ArcFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            ItemStack result = json.has("result")
                ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"))
                : ItemStack.EMPTY;
            List<MaterialStack> molten = new ArrayList<>();
            if (json.has("molten_outputs")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "molten_outputs");
                for (JsonElement element : array) {
                    JsonObject o = element.getAsJsonObject();
                    String material = GsonHelper.getAsString(o, "material");
                    int amount = GsonHelper.getAsInt(o, "amount");
                    molten.add(new MaterialStack(new ResourceLocation(Hbm1201resource.MODID, material), amount));
                }
            }
            int energy = GsonHelper.getAsInt(json, "energy", 1_000);
            int time = GsonHelper.getAsInt(json, "processingTime", 400);
            return new ArcFurnaceRecipe(id, ingredient, result, molten, energy, time);
        }

        @Override
        public ArcFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            int energy = buf.readVarInt();
            int time = buf.readVarInt();
            int count = buf.readVarInt();
            List<MaterialStack> molten = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ResourceLocation material = buf.readResourceLocation();
                int amount = buf.readVarInt();
                molten.add(new MaterialStack(material, amount));
            }
            return new ArcFurnaceRecipe(id, ingredient, result, molten, energy, time);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ArcFurnaceRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.energy);
            buf.writeVarInt(recipe.processingTime);
            buf.writeVarInt(recipe.moltenOutputs.size());
            for (MaterialStack stack : recipe.moltenOutputs) {
                buf.writeResourceLocation(stack.material());
                buf.writeVarInt(stack.amount());
            }
        }
    }
}
