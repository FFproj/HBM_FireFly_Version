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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201resource.Hbm1201resource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Electrolyser metal-mode recipe, ported from {@code ElectrolyserMetalRecipes}: one crystal (plus
 * 100 mB of nitric acid, consumed by the machine) electrolyses into up to two molten material
 * stacks and optional solid byproducts.
 *
 * <pre>
 * { "type": "hbm1201machine:electrolyser_metal",
 *   "input": "hbm1201resource:crystal_iron",
 *   "output1": ["iron", 432],
 *   "output2": ["titanium", 144],
 *   "byproducts": [{ "item": "hbm1201resource:powder_lithium_tiny", "count": 3 }],
 *   "duration": 600 }
 * </pre>
 *
 * <p>Material names use the resource namespace like the crucible recipes
 * ({@code "iron"} = {@code hbm1201resource:iron}); amounts are foundry quanta
 * (1 ingot = 72, 1 nugget = 8).</p>
 */
public class ElectrolyserMetalRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final ResourceLocation inputItem;
    private final MaterialStack output1;
    private final MaterialStack output2;
    private final List<ItemStack> byproducts;
    private final int duration;

    public ElectrolyserMetalRecipe(ResourceLocation id, ResourceLocation inputItem,
                                   @Nullable MaterialStack output1, @Nullable MaterialStack output2,
                                   List<ItemStack> byproducts, int duration) {
        this.id = id;
        this.inputItem = inputItem;
        this.output1 = output1;
        this.output2 = output2;
        this.byproducts = List.copyOf(byproducts);
        this.duration = Math.max(1, duration);
    }

    public ResourceLocation inputItem() { return inputItem; }
    @Nullable public MaterialStack output1() { return output1; }
    @Nullable public MaterialStack output2() { return output2; }
    public List<ItemStack> byproducts() { return byproducts; }
    public int duration() { return duration; }

    /** First recipe whose input item matches, or {@code null}. */
    @Nullable
    public static ElectrolyserMetalRecipe find(Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        Item item = stack.getItem();
        for (ElectrolyserMetalRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.ELECTROLYSER_METAL.get())) {
            if (ForgeRegistries.ITEMS.getValue(recipe.inputItem) == item) return recipe;
        }
        return null;
    }

    @Override public boolean matches(SimpleContainer inv, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return ItemStack.EMPTY; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeTypes.ELECTROLYSER_METAL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeTypes.ELECTROLYSER_METAL.get(); }

    public static class Serializer implements RecipeSerializer<ElectrolyserMetalRecipe> {

        @Override
        public ElectrolyserMetalRecipe fromJson(ResourceLocation id, JsonObject json) {
            ResourceLocation input = new ResourceLocation(GsonHelper.getAsString(json, "input"));
            if (ForgeRegistries.ITEMS.getValue(input) == null) {
                throw new com.google.gson.JsonSyntaxException(
                    "Unknown electrolyser metal input item " + input + " in " + id);
            }
            MaterialStack output1 = readStack(json, "output1");
            MaterialStack output2 = readStack(json, "output2");
            List<ItemStack> byproducts = new ArrayList<>();
            if (json.has("byproducts")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "byproducts");
                for (JsonElement element : array) {
                    JsonObject o = element.getAsJsonObject();
                    ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(o, "item"));
                    var item = itemId == null ? null : ForgeRegistries.ITEMS.getValue(itemId);
                    if (item == null) {
                        throw new com.google.gson.JsonSyntaxException(
                            "Unknown electrolyser metal byproduct " + itemId + " in " + id);
                    }
                    byproducts.add(new ItemStack(item, GsonHelper.getAsInt(o, "count", 1)));
                }
            }
            int duration = GsonHelper.getAsInt(json, "duration", 600);
            return new ElectrolyserMetalRecipe(id, input, output1, output2, byproducts, duration);
        }

        @Nullable
        private static MaterialStack readStack(JsonObject json, String key) {
            if (!json.has(key)) return null;
            JsonArray pair = GsonHelper.getAsJsonArray(json, key);
            String material = pair.get(0).getAsString();
            int amount = pair.get(1).getAsInt();
            return new MaterialStack(new ResourceLocation(Hbm1201resource.MODID, material), amount);
        }

        @Override
        public ElectrolyserMetalRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ResourceLocation input = buf.readResourceLocation();
            MaterialStack output1 = readStack(buf);
            MaterialStack output2 = readStack(buf);
            int count = buf.readVarInt();
            List<ItemStack> byproducts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) byproducts.add(buf.readItem());
            int duration = buf.readVarInt();
            return new ElectrolyserMetalRecipe(id, input, output1, output2, byproducts, duration);
        }

        @Nullable
        private static MaterialStack readStack(FriendlyByteBuf buf) {
            if (!buf.readBoolean()) return null;
            ResourceLocation material = buf.readResourceLocation();
            return new MaterialStack(material, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ElectrolyserMetalRecipe recipe) {
            buf.writeResourceLocation(recipe.inputItem);
            writeStack(buf, recipe.output1);
            writeStack(buf, recipe.output2);
            buf.writeVarInt(recipe.byproducts.size());
            for (ItemStack stack : recipe.byproducts) buf.writeItem(stack);
            buf.writeVarInt(recipe.duration);
        }

        private static void writeStack(FriendlyByteBuf buf, @Nullable MaterialStack stack) {
            buf.writeBoolean(stack != null);
            if (stack != null) {
                buf.writeResourceLocation(stack.material());
                buf.writeVarInt(stack.amount());
            }
        }
    }
}
