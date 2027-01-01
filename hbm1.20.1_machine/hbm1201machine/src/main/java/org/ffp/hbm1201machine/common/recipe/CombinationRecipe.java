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
 * Data-driven combination oven recipe (old {@code CombinationRecipes}): one input item, an optional
 * item output and an optional fluid output.
 *
 * <pre>
 * {
 *   "type": "hbm1201machine:combination",
 *   "input": { "tag": "forge:dusts/coal" },                  // or { "item": "minecraft:coal" }
 *   "output": { "item": "hbm1201resource:coke_coal", "count": 1 },   // optional
 *   "fluid":  { "fluid": "hbm1201resource:coalcreosote", "amount": 100 }  // optional
 * }
 * </pre>
 */
public class CombinationRecipe implements Recipe<SimpleContainer> {

    public record FluidSpec(Fluid fluid, int amount) {}

    private final ResourceLocation id;
    private final Ingredient input;
    @Nullable private final ItemStack output;
    @Nullable private final FluidSpec fluid;

    public CombinationRecipe(ResourceLocation id, Ingredient input, @Nullable ItemStack output,
                             @Nullable FluidSpec fluid) {
        this.id = id;
        this.input = input;
        this.output = output;
        this.fluid = fluid;
    }

    public Ingredient input() {
        return input;
    }

    @Nullable
    public ItemStack output() {
        return output == null ? null : output.copy();
    }

    @Nullable
    public FluidSpec fluid() {
        return fluid;
    }

    @Override
    public boolean matches(SimpleContainer container, Level level) {
        return container.getContainerSize() >= 1 && input.test(container.getItem(0));
    }

    @Override
    public ItemStack assemble(SimpleContainer container, RegistryAccess access) {
        return output == null ? ItemStack.EMPTY : output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return output == null ? ItemStack.EMPTY : output.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.COMBINATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.COMBINATION.get();
    }

    public static class Serializer implements RecipeSerializer<CombinationRecipe> {

        @Override
        public CombinationRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(json.get("input"));
            ItemStack output = json.has("output")
                ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"))
                : null;
            FluidSpec fluid = null;
            if (json.has("fluid")) {
                JsonObject object = GsonHelper.getAsJsonObject(json, "fluid");
                Fluid value = ForgeRegistries.FLUIDS.getValue(
                    new ResourceLocation(GsonHelper.getAsString(object, "fluid")));
                if (value != null) {
                    fluid = new FluidSpec(value, GsonHelper.getAsInt(object, "amount", 100));
                }
            }
            return new CombinationRecipe(id, input, output, fluid);
        }

        @Override
        public CombinationRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            ItemStack output = buf.readItem();
            FluidSpec fluid = null;
            if (buf.readBoolean()) {
                Fluid value = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
                fluid = new FluidSpec(value, buf.readVarInt());
            }
            return new CombinationRecipe(id, input, output.isEmpty() ? null : output, fluid);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CombinationRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeItem(recipe.output == null ? ItemStack.EMPTY : recipe.output);
            if (recipe.fluid == null) {
                buf.writeBoolean(false);
            } else {
                buf.writeBoolean(true);
                buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.fluid.fluid()));
                buf.writeVarInt(recipe.fluid.amount());
            }
        }
    }
}
