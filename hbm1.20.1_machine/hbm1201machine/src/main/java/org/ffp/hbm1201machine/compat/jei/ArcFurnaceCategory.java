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
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.ffp.hbm1201machine.Hbm1201machine;
import org.ffp.hbm1201machine.common.init.ModBlocks;
import org.ffp.hbm1201machine.common.recipe.ArcFurnaceRecipe;

/** JEI category for data-driven arc-furnace recipes (input item -> output item). */
public final class ArcFurnaceCategory implements IRecipeCategory<ArcFurnaceRecipe> {

    public static final RecipeType<ArcFurnaceRecipe> TYPE = RecipeType.create(
        Hbm1201machine.MODID, "arc_furnace", ArcFurnaceRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;
    private final Component title;

    public ArcFurnaceCategory(IGuiHelper helper) {
        this.background = helper.createBlankDrawable(90, 46);
        this.slot = helper.getSlotDrawable();
        this.icon = helper.createDrawableItemStack(
            new ItemStack(ModBlocks.MACHINES.get("machine_arc_furnace").get()));
        this.title = Component.translatable("jei.hbm1201machine.arc_furnace");
    }

    @Override
    public RecipeType<ArcFurnaceRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return title;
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
    public void setRecipe(IRecipeLayoutBuilder builder, ArcFurnaceRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 9)
            .setBackground(slot, -1, -1)
            .addIngredients(recipe.ingredient());
        RegistryAccess access = Minecraft.getInstance().level.registryAccess();
        builder.addSlot(RecipeIngredientRole.OUTPUT, 71, 9)
            .setBackground(slot, -1, -1)
            .addItemStack(recipe.getResultItem(access));
    }

    @Override
    public void draw(ArcFurnaceRecipe recipe, IRecipeSlotsView slots, net.minecraft.client.gui.GuiGraphics gui,
                     double mouseX, double mouseY) {
        Component info = Component.translatable("jei.hbm1201machine.arc_furnace.info",
            recipe.energy(), recipe.processingTime());
        gui.drawString(Minecraft.getInstance().font, info, 4, 34, 0x808080, false);
    }
}
