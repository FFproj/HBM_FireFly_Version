package org.ffp.hbm1201machine.compat.jei;

import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Transfer "warning" that keeps the JEI + button enabled: the item part of the recipe can be
 * filled, but something else (a fluid input) still has to be provided by hand. Shown as a tooltip
 * when hovering the button.
 */
public final class CosmeticTransferWarning implements IRecipeTransferError {

    private final Component message;

    public CosmeticTransferWarning(Component message) {
        this.message = message;
    }

    @Override
    public Type getType() {
        return Type.COSMETIC;
    }

    @Override
    public void showError(GuiGraphics guiGraphics, int mouseX, int mouseY,
                          IRecipeSlotsView recipeSlotsView, int recipeX, int recipeY) {
        guiGraphics.renderComponentTooltip(Minecraft.getInstance().font,
            List.of(message), mouseX, mouseY);
    }
}
