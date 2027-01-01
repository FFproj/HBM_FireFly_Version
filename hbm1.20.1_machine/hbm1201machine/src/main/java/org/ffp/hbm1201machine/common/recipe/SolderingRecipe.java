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
 * Data-driven soldering-station recipe (old {@code SolderingRecipes}): three ingredient groups
 * (toppings slots 0-2, PCB slots 3-4, solder slot 5), an optional fluid requirement and one item
 * output. Matching is group-local and order-independent, like the old per-group
 * {@code AStack} scan.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:soldering",
 *   "toppings": [ { "ingredient": { "item": "hbm1201resource:circuit_vacuum_tube" }, "count": 3 } ],
 *   "pcb":      [ { "ingredient": { "item": "hbm1201resource:circuit_pcb" }, "count": 4 } ],
 *   "solder":   [ { "ingredient": { "tag": "forge:wires/lead" }, "count": 4 } ],
 *   "fluid":    { "fluid": "hbm1201resource:sulfuric_acid", "amount": 1000 },  // optional
 *   "result":   { "item": "hbm1201resource:circuit_analog" },
 *   "duration": 100,
 *   "consumption": 100
 * }
 * </pre>
 *
 * <p>Slot groups are fixed by the machine: {@link #TOPPING_START}..{@link #TOPPING_START}+2,
 * {@link #PCB_START}..+1 and {@link #SOLDER_SLOT}.
 */
public class SolderingRecipe implements Recipe<SimpleContainer> {

    public static final int TOPPING_START = 0;
    public static final int TOPPING_COUNT = 3;
    public static final int PCB_START = 3;
    public static final int PCB_COUNT = 2;
    public static final int SOLDER_SLOT = 5;
    public static final int INPUT_SLOTS = 6;

    public record IngredientSpec(Ingredient ingredient, int count) {}

    public record FluidSpec(Fluid fluid, int amount) {}

    private final ResourceLocation id;
    private final List<IngredientSpec> toppings;
    private final List<IngredientSpec> pcb;
    private final List<IngredientSpec> solder;
    @Nullable private final FluidSpec fluid;
    private final ItemStack result;
    private final int duration;
    private final long consumption;

    public SolderingRecipe(ResourceLocation id, List<IngredientSpec> toppings,
                           List<IngredientSpec> pcb, List<IngredientSpec> solder,
                           @Nullable FluidSpec fluid, ItemStack result, int duration,
                           long consumption) {
        this.id = id;
        this.toppings = List.copyOf(toppings);
        this.pcb = List.copyOf(pcb);
        this.solder = List.copyOf(solder);
        this.fluid = fluid;
        this.result = result;
        this.duration = duration;
        this.consumption = consumption;
    }

    public List<IngredientSpec> toppings() {
        return toppings;
    }

    public List<IngredientSpec> pcb() {
        return pcb;
    }

    public List<IngredientSpec> solder() {
        return solder;
    }

    @Nullable
    public FluidSpec fluid() {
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
     * Group-local, order-independent match. Returns per-slot counts to consume, or {@code null}.
     * The input list must be the six machine slots in slot order.
     */
    public int @Nullable [] takeCounts(List<ItemStack> inputs) {
        if (inputs.size() < INPUT_SLOTS) return null;
        int[] taken = new int[INPUT_SLOTS];
        if (!matchGroup(inputs, taken, TOPPING_START, TOPPING_COUNT, toppings)) return null;
        if (!matchGroup(inputs, taken, PCB_START, PCB_COUNT, pcb)) return null;
        if (!matchGroup(inputs, taken, SOLDER_SLOT, 1, solder)) return null;
        return taken;
    }

    private static boolean matchGroup(List<ItemStack> inputs, int[] taken, int start, int length,
                                      List<IngredientSpec> specs) {
        for (IngredientSpec spec : specs) {
            int remaining = spec.count();
            for (int i = start; i < start + length && remaining > 0; i++) {
                ItemStack stack = inputs.get(i);
                if (stack.isEmpty() || !spec.ingredient().test(stack)) continue;
                int available = stack.getCount() - taken[i];
                if (available <= 0) continue;
                int take = Math.min(remaining, available);
                taken[i] += take;
                remaining -= take;
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    public boolean matchesInputs(List<ItemStack> inputs) {
        return takeCounts(inputs) != null;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        List<ItemStack> inputs = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) inputs.add(container.getItem(i));
        return matchesInputs(inputs);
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
        return ModRecipeTypes.SOLDERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SOLDERING.get();
    }

    public static class Serializer implements RecipeSerializer<SolderingRecipe> {

        @Override
        public SolderingRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<IngredientSpec> toppings = readGroup(json, "toppings");
            List<IngredientSpec> pcb = readGroup(json, "pcb");
            List<IngredientSpec> solder = readGroup(json, "solder");
            FluidSpec fluid = null;
            if (json.has("fluid")) {
                JsonObject object = GsonHelper.getAsJsonObject(json, "fluid");
                Fluid value = ForgeRegistries.FLUIDS.getValue(
                    new ResourceLocation(GsonHelper.getAsString(object, "fluid")));
                if (value != null) {
                    fluid = new FluidSpec(value, GsonHelper.getAsInt(object, "amount", 1_000));
                }
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(
                GsonHelper.getAsJsonObject(json, "result"));
            int duration = GsonHelper.getAsInt(json, "duration", 100);
            long consumption = GsonHelper.getAsLong(json, "consumption", 100L);
            return new SolderingRecipe(id, toppings, pcb, solder, fluid, result, duration,
                consumption);
        }

        private static List<IngredientSpec> readGroup(JsonObject json, String key) {
            List<IngredientSpec> specs = new ArrayList<>();
            if (!json.has(key)) return specs;
            JsonArray array = GsonHelper.getAsJsonArray(json, key);
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                Ingredient ingredient = Ingredient.fromJson(object.get("ingredient"));
                int count = GsonHelper.getAsInt(object, "count", 1);
                specs.add(new IngredientSpec(ingredient, count));
            }
            return specs;
        }

        @Override
        public SolderingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            List<IngredientSpec> toppings = readGroup(buf);
            List<IngredientSpec> pcb = readGroup(buf);
            List<IngredientSpec> solder = readGroup(buf);
            FluidSpec fluid = null;
            if (buf.readBoolean()) {
                Fluid value = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                fluid = new FluidSpec(value, buf.readVarInt());
            }
            ItemStack result = buf.readItem();
            int duration = buf.readVarInt();
            long consumption = buf.readVarLong();
            return new SolderingRecipe(id, toppings, pcb, solder, fluid, result, duration,
                consumption);
        }

        private static List<IngredientSpec> readGroup(FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<IngredientSpec> specs = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                specs.add(new IngredientSpec(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            return specs;
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, SolderingRecipe recipe) {
            writeGroup(buf, recipe.toppings);
            writeGroup(buf, recipe.pcb);
            writeGroup(buf, recipe.solder);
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

        private static void writeGroup(FriendlyByteBuf buf, List<IngredientSpec> specs) {
            buf.writeVarInt(specs.size());
            for (IngredientSpec spec : specs) {
                spec.ingredient().toNetwork(buf);
                buf.writeVarInt(spec.count());
            }
        }
    }
}
