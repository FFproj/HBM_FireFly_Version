package org.ffp.hbm1201machine.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Function;

/** Reusable JEI category for machines whose inputs/outputs include fluids. */
public final class FluidMachineCategory<T> implements IRecipeCategory<T> {

    public interface Layout<T> {
        void layout(IRecipeLayoutBuilder builder, IDrawable slot, T recipe);
    }

    public record Spec<T>(RecipeType<T> type, Component title, ItemStack icon, ItemStack catalyst,
                          int width, int height, Layout<T> layout,
                          @Nullable Function<T, Component> info) {

        /** Default 90x46 layout, matching the single-in/single-out categories. */
        public Spec(RecipeType<T> type, Component title, ItemStack icon, ItemStack catalyst,
                    Layout<T> layout, @Nullable Function<T, Component> info) {
            this(type, title, icon, catalyst, 90, 46, layout, info);
        }
    }

    private final Spec<T> spec;
    private final IDrawable background;
    private final IDrawable slot;
    private final IDrawable icon;

    public FluidMachineCategory(IGuiHelper helper, Spec<T> spec) {
        this.spec = spec;
        this.background = helper.createBlankDrawable(spec.width(), spec.height());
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
        spec.layout().layout(builder, slot, recipe);
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics gui, double mouseX, double mouseY) {
        if (spec.info() == null) return;
        Component info = spec.info().apply(recipe);
        if (info != null) {
            gui.drawString(Minecraft.getInstance().font, info, 4, spec.height() - 12, 0x808080, false);
        }
    }
}
