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
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.material.MaterialShape;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201resource.Hbm1201resource;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven rotary furnace recipe (old {@code RotaryFurnaceRecipes}): up to three item inputs,
 * one optional fluid input, and a molten-material output.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:rotary_furnace",
 *   "inputs": [
 *     { "tag": "forge:ingots/iron", "count": 1 },
 *     { "item": "hbm1201resource:coke_coal" }
 *   ],
 *   "fluid": { "id": "lightoil", "amount": 100 },
 *   "output": { "material": "steel", "shape": "ingot", "count": 1 },
 *   "duration": 100,
 *   "steam": 100
 * }
 * </pre>
 *
 * <p>{@code count} defaults to 1. {@code output.amount} is expressed in quanta via
 * {@code shape × count} (1 ingot = 72 quanta, 1 block = 648). A bare array form
 * {@code "output": ["steel", 72]} is also accepted for parity with the crucible recipes.
 */
public class RotaryFurnaceRecipe implements Recipe<SimpleContainer> {

    /** One ingredient plus the stack size it consumes. */
    public record Input(Ingredient ingredient, int count) {
        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && stack.getCount() >= count && ingredient.test(stack);
        }
    }

    private final ResourceLocation id;
    private final List<Input> inputs;
    private final String fluidId;
    private final int fluidAmount;
    private final ResourceLocation outputMaterial;
    private final int outputAmount;
    private final int duration;
    private final int steam;

    public RotaryFurnaceRecipe(ResourceLocation id, List<Input> inputs, String fluidId,
                               int fluidAmount, ResourceLocation outputMaterial, int outputAmount,
                               int duration, int steam) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.fluidId = fluidId == null ? "" : fluidId;
        this.fluidAmount = Math.max(0, fluidAmount);
        this.outputMaterial = outputMaterial;
        this.outputAmount = Math.max(1, outputAmount);
        this.duration = Math.max(1, duration);
        this.steam = Math.max(0, steam);
    }

    public List<Input> inputs() { return inputs; }
    public String fluidId() { return fluidId; }
    public int fluidAmount() { return fluidAmount; }
    public ResourceLocation outputMaterial() { return outputMaterial; }
    public int outputAmount() { return outputAmount; }
    public int duration() { return duration; }
    public int steam() { return steam; }

    /** True when {@code stacks} (the three item slots) contain this recipe's inputs. */
    public boolean matchesStacks(List<ItemStack> stacks) {
        boolean[] used = new boolean[stacks.size()];
        for (Input input : inputs) {
            boolean found = false;
            for (int i = 0; i < stacks.size(); i++) {
                if (used[i] || !input.matches(stacks.get(i))) continue;
                used[i] = true;
                found = true;
                break;
            }
            if (!found) return false;
        }
        return true;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        List<ItemStack> stacks = new ArrayList<>(container.getContainerSize());
        for (int i = 0; i < container.getContainerSize(); i++) stacks.add(container.getItem(i));
        return matchesStacks(stacks);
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
        return ModRecipeTypes.ROTARY_FURNACE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.ROTARY_FURNACE.get();
    }

    public static class Serializer implements RecipeSerializer<RotaryFurnaceRecipe> {

        @Override
        public RotaryFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<Input> inputs = new ArrayList<>();
            if (json.has("inputs")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "inputs");
                for (JsonElement element : array) {
                    JsonObject entry = element.getAsJsonObject();
                    int count = Math.max(1, GsonHelper.getAsInt(entry, "count", 1));
                    inputs.add(new Input(Ingredient.fromJson(entry), count));
                }
            }
            String fluidId = "";
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluid = GsonHelper.getAsJsonObject(json, "fluid");
                fluidId = GsonHelper.getAsString(fluid, "id");
                fluidAmount = GsonHelper.getAsInt(fluid, "amount");
            }
            ResourceLocation material;
            int amount;
            JsonElement output = GsonHelper.getNonNull(json, "output");
            if (output.isJsonArray()) {
                JsonArray pair = output.getAsJsonArray();
                material = materialId(pair.get(0).getAsString());
                amount = pair.get(1).getAsInt();
            } else {
                JsonObject object = output.getAsJsonObject();
                material = materialId(GsonHelper.getAsString(object, "material"));
                String shapeName = GsonHelper.getAsString(object, "shape", "ingot");
                int count = Math.max(1, GsonHelper.getAsInt(object, "count", 1));
                MaterialShape shape = shapeByName(shapeName);
                amount = shape.q(count);
            }
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            int steam = GsonHelper.getAsInt(json, "steam", 100);
            return new RotaryFurnaceRecipe(id, inputs, fluidId, fluidAmount, material, amount,
                duration, steam);
        }

        @Override
        public RotaryFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int count = buf.readVarInt();
            List<Input> inputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                inputs.add(new Input(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            String fluidId = buf.readUtf();
            int fluidAmount = buf.readVarInt();
            ResourceLocation material = buf.readResourceLocation();
            int amount = buf.readVarInt();
            int duration = buf.readVarInt();
            int steam = buf.readVarInt();
            return new RotaryFurnaceRecipe(id, inputs, fluidId, fluidAmount, material, amount,
                duration, steam);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, RotaryFurnaceRecipe recipe) {
            buf.writeVarInt(recipe.inputs.size());
            for (Input input : recipe.inputs) {
                input.ingredient().toNetwork(buf);
                buf.writeVarInt(input.count());
            }
            buf.writeUtf(recipe.fluidId);
            buf.writeVarInt(recipe.fluidAmount);
            buf.writeResourceLocation(recipe.outputMaterial);
            buf.writeVarInt(recipe.outputAmount);
            buf.writeVarInt(recipe.duration);
            buf.writeVarInt(recipe.steam);
        }

        private static ResourceLocation materialId(String name) {
            return name.contains(":") ? new ResourceLocation(name)
                : new ResourceLocation(Hbm1201resource.MODID, name);
        }

        private static MaterialShape shapeByName(String name) {
            for (MaterialShape shape : MaterialShape.values()) {
                if (shape.name().equalsIgnoreCase(name) || shape.prefix().equalsIgnoreCase(name)) {
                    return shape;
                }
            }
            return MaterialShape.INGOT;
        }
    }
}
