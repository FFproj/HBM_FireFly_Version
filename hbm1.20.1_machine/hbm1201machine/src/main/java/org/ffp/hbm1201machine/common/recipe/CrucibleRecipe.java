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
import net.minecraft.world.level.Level;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201resource.Hbm1201resource;

import java.util.ArrayList;
import java.util.List;

/**
 * Crucible alloying recipe (old {@code CrucibleRecipe}): material stacks in, material stacks out,
 * applied every {@code frequency} ticks while the input mixture is present.
 *
 * <pre>
 * { "type": "hbm1201machine:crucible", "name": "crucible.steel", "frequency": 20,
 *   "input": [["iron", 16], ["carbon", 24], ["flux", 8]],
 *   "output": [["steel", 16]] }
 * </pre>
 */
public class CrucibleRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final String name;
    private final int frequency;
    private final List<MaterialStack> inputs;
    private final List<MaterialStack> outputs;

    public CrucibleRecipe(ResourceLocation id, String name, int frequency,
                          List<MaterialStack> inputs, List<MaterialStack> outputs) {
        this.id = id;
        this.name = name;
        this.frequency = Math.max(1, frequency);
        this.inputs = List.copyOf(inputs);
        this.outputs = List.copyOf(outputs);
    }

    public String name() {
        return name;
    }

    public int frequency() {
        return frequency;
    }

    public List<MaterialStack> inputs() {
        return inputs;
    }

    public List<MaterialStack> outputs() {
        return outputs;
    }

    public int inputAmount() {
        int total = 0;
        for (MaterialStack stack : inputs) total += stack.amount();
        return total;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return false; // material matching is done by the crucible itself
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return ItemStack.EMPTY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.CRUCIBLE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CRUCIBLE.get();
    }

    public static class Serializer implements RecipeSerializer<CrucibleRecipe> {

        @Override
        public CrucibleRecipe fromJson(ResourceLocation id, JsonObject json) {
            String name = GsonHelper.getAsString(json, "name", id.toString());
            int frequency = GsonHelper.getAsInt(json, "frequency", 20);
            List<MaterialStack> inputs = readStacks(json, "input");
            List<MaterialStack> outputs = readStacks(json, "output");
            return new CrucibleRecipe(id, name, frequency, inputs, outputs);
        }

        private static List<MaterialStack> readStacks(JsonObject json, String key) {
            List<MaterialStack> stacks = new ArrayList<>();
            JsonArray array = GsonHelper.getAsJsonArray(json, key);
            for (JsonElement element : array) {
                JsonArray pair = element.getAsJsonArray();
                String material = pair.get(0).getAsString();
                int amount = pair.get(1).getAsInt();
                stacks.add(new MaterialStack(
                    new ResourceLocation(Hbm1201resource.MODID, material), amount));
            }
            return stacks;
        }

        @Override
        public CrucibleRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            String name = buf.readUtf();
            int frequency = buf.readVarInt();
            List<MaterialStack> inputs = readStacks(buf);
            List<MaterialStack> outputs = readStacks(buf);
            return new CrucibleRecipe(id, name, frequency, inputs, outputs);
        }

        private static List<MaterialStack> readStacks(FriendlyByteBuf buf) {
            int count = buf.readVarInt();
            List<MaterialStack> stacks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ResourceLocation material = buf.readResourceLocation();
                stacks.add(new MaterialStack(material, buf.readVarInt()));
            }
            return stacks;
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CrucibleRecipe recipe) {
            buf.writeUtf(recipe.name);
            buf.writeVarInt(recipe.frequency);
            writeStacks(buf, recipe.inputs);
            writeStacks(buf, recipe.outputs);
        }

        private static void writeStacks(FriendlyByteBuf buf, List<MaterialStack> stacks) {
            buf.writeVarInt(stacks.size());
            for (MaterialStack stack : stacks) {
                buf.writeResourceLocation(stack.material());
                buf.writeVarInt(stack.amount());
            }
        }
    }
}
