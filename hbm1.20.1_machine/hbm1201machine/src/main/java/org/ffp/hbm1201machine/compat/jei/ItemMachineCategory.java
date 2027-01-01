package org.ffp.hbm1201machine.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.function.Function;

/** Reusable JEI category for machines that turn one item into one item. */
public final class ItemMachineCategory<T> implements IRecipeCategory<T> {

    /** Per-machine description of how to read a recipe. */
    public record Spec<T>(RecipeType<T> type, Component title, ItemStack icon, ItemStack catalyst,
                          Function<T, Ingredient> input, Function<T, ItemStack> output,
                          @Nullable Function<T, Component> info) {
    }

    private final Spec<T> spec;
    private final IDrawable background;
    private final IDrawable slot;
    private final IDrawable icon;

    public ItemMachineCategory(IGuiHelper helper, Spec<T> spec) {
        this.spec = spec;
        this.background = helper.createBlankDrawable(90, 46);
        this.slot = helper.getSlotDrawable();
        this.icon = helper.createDrawableItemStack(spec.icon());
    }

    public Spec<T> spec() {
        return spec;
    }

    @Override
    public RecipeType<T> getRecipeType() {
        return spec.type();
    }

    @Override
    public Component getTitle() {
        return spec.title();
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
            .setBackground(slot, -1, -1)
            .addIngredients(spec.input().apply(recipe));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 71, 9)
            .setBackground(slot, -1, -1)
            .addItemStack(spec.output().apply(recipe));
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics gui, double mouseX, double mouseY) {
        if (spec.info() == null) return;
        Component info = spec.info().apply(recipe);
        if (info != null) {
            gui.drawString(Minecraft.getInstance().font, info, 4, 34, 0x808080, false);
        }
    }
}
