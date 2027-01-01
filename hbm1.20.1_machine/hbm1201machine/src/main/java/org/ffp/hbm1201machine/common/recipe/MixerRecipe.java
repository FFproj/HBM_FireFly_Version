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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import com.fireflytech.core.api.fluid.FluidIds;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven mixer recipe variant (old {@code MixerRecipes.MixerRecipe}): an output fluid plus
 * optional input1/input2 fluids and an optional solid ingredient. One JSON file per variant; the
 * behavior selects a variant for the current output tank type.
 */
public class MixerRecipe implements Recipe<SimpleContainer> {

    private final ResourceLocation id;
    private final Fluid outputFluid;
    private final int outputAmount;
    private final int duration;
    @Nullable private final FluidStack input1;
    @Nullable private final FluidStack input2;
    @Nullable private final Ingredient solidInput;
    private final int solidCount;

    public MixerRecipe(ResourceLocation id, Fluid outputFluid, int outputAmount, int duration,
                       @Nullable FluidStack input1, @Nullable FluidStack input2,
                       @Nullable Ingredient solidInput, int solidCount) {
        this.id = id;
        this.outputFluid = outputFluid;
        this.outputAmount = outputAmount;
        this.duration = Math.max(1, duration);
        this.input1 = input1;
        this.input2 = input2;
        this.solidInput = solidInput;
        this.solidCount = Math.max(0, solidCount);
    }

    public Fluid outputFluid() { return outputFluid; }
    public int outputAmount() { return outputAmount; }
    public int duration() { return duration; }
    @Nullable public FluidStack input1() { return input1; }
    @Nullable public FluidStack input2() { return input2; }
    @Nullable public Ingredient solidInput() { return solidInput; }
    public int solidCount() { return solidCount; }

    /** All variants for an output fluid, in datapack order. */
    public static List<MixerRecipe> findAll(Level level, @Nullable Fluid output) {
        if (output == null) return List.of();
        Fluid canonical = FluidIds.canonical(output);
        List<MixerRecipe> result = new ArrayList<>();
        for (MixerRecipe recipe : level.getRecipeManager()
            .getAllRecipesFor(ModRecipeTypes.MIXER.get())) {
            if (FluidIds.canonical(recipe.outputFluid) == canonical) result.add(recipe);
        }
        // Recipe-manager iteration order is not a stable UI contract; sort by id so the GUI's
        // "Recipe N / M" numbers are deterministic (naphtha, naphtha_coker, naphtha_crack,
        // naphtha_ds for the solvent group).
        result.sort(java.util.Comparator.comparing(recipe -> recipe.getId().toString()));
        return result;
    }

    @Override
    public boolean matches(SimpleContainer inv, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(SimpleContainer inv, RegistryAccess access) {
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
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.MIXER_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.MIXER.get();
    }

    public static class Serializer implements RecipeSerializer<MixerRecipe> {
        @Override
        public MixerRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject out = GsonHelper.getAsJsonObject(json, "output");
            Fluid outputFluid = fluid(GsonHelper.getAsString(out, "fluid"));
            if (outputFluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown mixer output fluid in " + id);
            }
            int outputAmount = GsonHelper.getAsInt(out, "amount", 1_000);
            int duration = GsonHelper.getAsInt(out, "duration", 50);
            FluidStack input1 = json.has("input1") ? readFluid(json.getAsJsonObject("input1")) : null;
            FluidStack input2 = json.has("input2") ? readFluid(json.getAsJsonObject("input2")) : null;
            Ingredient solid = json.has("solid") ? Ingredient.fromJson(json.get("solid")) : null;
            int solidCount = GsonHelper.getAsInt(json, "solidCount", 1);
            return new MixerRecipe(id, outputFluid, outputAmount, duration, input1, input2,
                solid, solid != null ? solidCount : 0);
        }

        private static FluidStack readFluid(JsonObject json) {
            Fluid fluid = fluid(GsonHelper.getAsString(json, "fluid"));
            if (fluid == null) {
                throw new com.google.gson.JsonSyntaxException("Unknown mixer input fluid");
            }
            return new FluidStack(fluid, GsonHelper.getAsInt(json, "amount", 1));
        }

        @Override
        public MixerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Fluid output = ForgeRegistries.FLUIDS.getValue(buf.readResourceLocation());
            int outputAmount = buf.readVarInt();
            int duration = buf.readVarInt();
            FluidStack input1 = buf.readBoolean() ? buf.readFluidStack() : null;
            FluidStack input2 = buf.readBoolean() ? buf.readFluidStack() : null;
            Ingredient solid = buf.readBoolean() ? Ingredient.fromNetwork(buf) : null;
            int solidCount = buf.readVarInt();
            return new MixerRecipe(id, output, outputAmount, duration, input1, input2, solid,
                solidCount);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, MixerRecipe recipe) {
            buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(recipe.outputFluid));
            buf.writeVarInt(recipe.outputAmount);
            buf.writeVarInt(recipe.duration);
            buf.writeBoolean(recipe.input1 != null);
            if (recipe.input1 != null) buf.writeFluidStack(recipe.input1);
            buf.writeBoolean(recipe.input2 != null);
            if (recipe.input2 != null) buf.writeFluidStack(recipe.input2);
            buf.writeBoolean(recipe.solidInput != null);
            if (recipe.solidInput != null) recipe.solidInput.toNetwork(buf);
            buf.writeVarInt(recipe.solidCount);
        }

        @Nullable
        private static Fluid fluid(String id) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            return key == null ? null : ForgeRegistries.FLUIDS.getValue(key);
        }
    }
}
