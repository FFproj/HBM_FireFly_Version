package org.ffp.hbm1201machine.common.recipe;

import com.google.gson.JsonArray;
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
import org.jetbrains.annotations.Nullable;

/**
 * Old {@code ParticleAcceleratorRecipe}: two particle capsules collide at or above the recipe's
 * momentum and produce one or two outputs. The order of the two inputs does not matter.
 */
public class ParticleAcceleratorRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Ingredient input1;
    private final Ingredient input2;
    private final int momentum;
    private final ItemStack output1;
    @Nullable
    private final ItemStack output2;

    public ParticleAcceleratorRecipe(ResourceLocation id, Ingredient input1, Ingredient input2,
                                     int momentum, ItemStack output1, @Nullable ItemStack output2) {
        this.id = id;
        this.input1 = input1;
        this.input2 = input2;
        this.momentum = momentum;
        this.output1 = output1;
        this.output2 = output2;
    }

    public Ingredient input1() {
        return input1;
    }

    public Ingredient input2() {
        return input2;
    }

    public int momentum() {
        return momentum;
    }

    public ItemStack output1() {
        return output1;
    }

    @Nullable
    public ItemStack output2() {
        return output2;
    }

    /** Order-independent input match, like the old {@code matchesRecipe}. */
    public boolean matchesInputs(ItemStack a, ItemStack b) {
        return (input1.test(a) && input2.test(b)) || (input1.test(b) && input2.test(a));
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return inv.getContainerSize() >= 2 && matchesInputs(inv.getItem(0), inv.getItem(1));
    }

    @Override
    public ItemStack assemble(SimpleContainer inv, RegistryAccess access) {
        return output1.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return output1.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.PARTICLE_ACCELERATOR_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.PARTICLE_ACCELERATOR.get();
    }

    public static class Serializer implements RecipeSerializer<ParticleAcceleratorRecipe> {

        @Override
        public ParticleAcceleratorRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputs = GsonHelper.getAsJsonArray(json, "inputs");
            Ingredient input1 = Ingredient.fromJson(inputs.get(0));
            Ingredient input2;
            if (inputs.size() > 1) {
                input2 = Ingredient.fromJson(inputs.get(1));
            } else {
                input2 = Ingredient.EMPTY;
            }
            int momentum = GsonHelper.getAsInt(json, "momentum", 0);

            JsonArray outputs = GsonHelper.getAsJsonArray(json, "outputs");
            ItemStack output1 = ShapedRecipe.itemStackFromJson(outputs.get(0).getAsJsonObject());
            ItemStack output2;
            if (outputs.size() > 1) {
                output2 = ShapedRecipe.itemStackFromJson(outputs.get(1).getAsJsonObject());
            } else {
                output2 = null;
            }
            return new ParticleAcceleratorRecipe(id, input1, input2, momentum, output1, output2);
        }

        @Override
        public ParticleAcceleratorRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient input1 = Ingredient.fromNetwork(buf);
            Ingredient input2 = Ingredient.fromNetwork(buf);
            int momentum = buf.readVarInt();
            ItemStack output1 = buf.readItem();
            ItemStack output2 = buf.readItem();
            if (output2.isEmpty()) output2 = null;
            return new ParticleAcceleratorRecipe(id, input1, input2, momentum, output1,
                output2);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ParticleAcceleratorRecipe recipe) {
            recipe.input1.toNetwork(buf);
            recipe.input2.toNetwork(buf);
            buf.writeVarInt(recipe.momentum);
            buf.writeItem(recipe.output1);
            buf.writeItem(recipe.output2 == null ? ItemStack.EMPTY : recipe.output2);
        }
    }
}
