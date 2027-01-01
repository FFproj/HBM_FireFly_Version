package org.ffp.hbm1201machine.common.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201machine.common.init.ModItems;
import org.ffp.hbm1201machine.common.init.ModRecipeTypes;
import org.ffp.hbm1201machine.common.item.ItemRbmkFuelRod;
import org.ffp.hbm1201machine.common.item.RbmkPelletItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 1091: dynamic RBMK fuel-rod recycling (old {@code RBMKRodDisassemblyHandler}, CE
 * {@code RBMKFuelDisassemblyRecipe}).
 *
 * <p>A cool rod (core and hull heat below 50) with 0..99% enrichment disassembles into eight
 * stage pellets; the stage is 1.7's metadata: {@code 0..4} depletion = {@code 4 - ceil(enrichment*5-1)}
 * (clamped 0..4), plus 5 when xenon poison is at least 50%. An unrecycled rod (enrichment above
 * 99%) returns nothing. The empty rod remains in the grid (1.7 {@code setContainerItem}).</p>
 */
public class RbmkDisassemblyRecipe implements Recipe<CraftingContainer> {

    public static final double MAX_ENRICHMENT = 0.99D;
    public static final double MAX_HEAT = 50.0D;
    public static final int PELLET_COUNT = 8;

    private final ResourceLocation id;
    private final Ingredient rodIngredient;
    private final ItemStack freshResult;

    public RbmkDisassemblyRecipe(ResourceLocation id, Ingredient rodIngredient,
                                 ItemStack freshResult) {
        this.id = id;
        this.rodIngredient = rodIngredient;
        this.freshResult = freshResult;
    }

    /** Maps a rod item to its pellet item by registry path ({@code rbmk_fuel_x -> rbmk_pellet_x}). */
    public static ItemStack pelletFor(ItemStack rod) {
        if (rod.isEmpty() || !(rod.getItem() instanceof ItemRbmkFuelRod)) return ItemStack.EMPTY;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(rod.getItem());
        if (key == null) return ItemStack.EMPTY;
        String path = key.getPath();
        if (!path.startsWith("rbmk_fuel_")) return ItemStack.EMPTY;
        RegistryObject<Item> pellet = ModItems.RBMK_PELLETS.get(
            "rbmk_pellet_" + path.substring("rbmk_fuel_".length()));
        return pellet == null ? ItemStack.EMPTY : new ItemStack(pellet.get());
    }

    /** CE/1.7 gate: linked rod, heat below 50 and enrichment no more than 99%. */
    public static boolean canDisassemble(ItemStack rod) {
        if (rod.isEmpty() || !(rod.getItem() instanceof ItemRbmkFuelRod)) return false;
        if (pelletFor(rod).isEmpty()) return false;
        if (ItemRbmkFuelRod.getHullHeat(rod) >= MAX_HEAT) return false;
        if (ItemRbmkFuelRod.getCoreHeat(rod) >= MAX_HEAT) return false;
        return ItemRbmkFuelRod.getEnrichment(rod) <= MAX_ENRICHMENT;
    }

    /** 1.7 metadata-style pellet stage 0..9 for this rod (depletion 0..4 + xenon flag). */
    public static int stageFor(ItemStack rod) {
        double enrichment = ItemRbmkFuelRod.getEnrichment(rod);
        int depletion = 4 - Mth.clamp((int) Math.ceil(enrichment * 5.0D - 1.0D), 0, 4);
        boolean xenon = ItemRbmkFuelRod.getPoison(rod) >= 0.5D;
        return depletion + (xenon ? 5 : 0);
    }

    private static int rodSlot(CraftingContainer container) {
        int found = -1;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) continue;
            if (found >= 0) return -2; // more than one occupied slot
            found = i;
        }
        return found;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        int slot = rodSlot(container);
        if (slot < 0) return false;
        ItemStack rod = container.getItem(slot);
        return rodIngredient.test(rod) && canDisassemble(rod);
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        int slot = rodSlot(container);
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack rod = container.getItem(slot);
        if (!rodIngredient.test(rod) || !canDisassemble(rod)) return ItemStack.EMPTY;
        ItemStack pellet = pelletFor(rod);
        if (pellet.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = RbmkPelletItem.withStage(pellet.getItem(), stageFor(rod));
        out.setCount(PELLET_COUNT);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return freshResult.copy();
    }

    @Override
    public net.minecraft.core.NonNullList<Ingredient> getIngredients() {
        return net.minecraft.core.NonNullList.of(Ingredient.EMPTY, rodIngredient);
    }

    /** Fresh-pellet display stack for JEI. */
    public ItemStack displayResult() {
        return freshResult.copy();
    }

    @Override
    public ItemStack getToastSymbol() {
        return freshResult.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.RBMK_DISASSEMBLY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.RBMK_DISASSEMBLY.get();
    }

    @Override
    public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        net.minecraft.core.NonNullList<ItemStack> remaining =
            net.minecraft.core.NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) {
                remaining.set(i, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
                break;
            }
        }
        return remaining;
    }

    public static class Serializer implements RecipeSerializer<RbmkDisassemblyRecipe> {

        @Override
        public RbmkDisassemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            String rodId = GsonHelper.getAsString(json, "rod");
            ResourceLocation key = new ResourceLocation(rodId);
            Item rod = ForgeRegistries.ITEMS.getValue(key);
            if (rod == null) throw new IllegalStateException("Unknown RBMK rod " + rodId);
            ItemStack fresh = pelletFor(new ItemStack(rod));
            if (fresh.isEmpty()) throw new IllegalStateException("No pellet for " + rodId);
            fresh.setCount(PELLET_COUNT);
            return new RbmkDisassemblyRecipe(id, Ingredient.of(rod), fresh);
        }

        @Override
        public RbmkDisassemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient rod = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            return new RbmkDisassemblyRecipe(id, rod, result);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, RbmkDisassemblyRecipe recipe) {
            recipe.rodIngredient.toNetwork(buf);
            buf.writeItem(recipe.freshResult);
        }
    }
}
