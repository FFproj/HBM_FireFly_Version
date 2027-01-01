package org.ffp.hbm1201machine.compat.jei;

import com.fireflytech.core.common.network.Network;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Recipe;
import org.ffp.hbm1201machine.common.network.MachineFillLogic;
import org.ffp.hbm1201machine.common.network.MachineFillPacket;
import org.ffp.hbm1201machine.common.network.MachineFillSpecs;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Generic JEI "fill machine" handler for count-based recipes. The recipe-specific item list comes
 * from a {@link SpecSource}; a {@code null} list means the recipe needs a fluid and the button
 * shows the fluid tooltip. Feasibility is simulated client-side; the actual move is done by the
 * server from the recipe id (never from a client item list).
 */
public final class MachineFillTransferHandler<C extends AbstractContainerMenu, R extends Recipe<?>>
        implements IRecipeTransferHandler<C, R> {

    @FunctionalInterface
    public interface SpecSource<C, R> {
        @Nullable
        MachineFillSpecs.FillPlan specs(C menu, R recipe);
    }

    private final IRecipeTransferHandlerHelper helper;
    private final Class<C> containerClass;
    private final MenuType<C> menuType;
    private final RecipeType<R> recipeType;
    private final int inputStart;
    private final int inputCount;
    private final int inventoryStart;
    private final SpecSource<C, R> source;

    public MachineFillTransferHandler(IRecipeTransferHandlerHelper helper,
                                      Class<C> containerClass, MenuType<C> menuType,
                                      RecipeType<R> recipeType, int inputStart, int inputCount,
                                      int inventoryStart, SpecSource<C, R> source) {
        this.helper = helper;
        this.containerClass = containerClass;
        this.menuType = menuType;
        this.recipeType = recipeType;
        this.inputStart = inputStart;
        this.inputCount = inputCount;
        this.inventoryStart = inventoryStart;
        this.source = source;
    }

    @Override
    public Class<? extends C> getContainerClass() {
        return containerClass;
    }

    @Override
    public Optional<MenuType<C>> getMenuType() {
        return Optional.of(menuType);
    }

    @Override
    public RecipeType<R> getRecipeType() {
        return recipeType;
    }

    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(C container, R recipe,
                                               IRecipeSlotsView recipeSlots, Player player,
                                               boolean maxTransfer, boolean doTransfer) {
        MachineFillSpecs.FillPlan plan = source.specs(container, recipe);
        if (plan == null) {
            return helper.createUserErrorWithTooltip(
                Component.translatable("jei.hbm1201machine.transfer.fluid"));
        }
        List<Slot> craft = container.slots.subList(inputStart, inputStart + inputCount);
        List<Slot> inventory = container.slots.subList(inventoryStart, inventoryStart + 36);
        if (!MachineFillLogic.fill(craft, inventory, plan.specs(), false)) {
            return helper.createUserErrorWithTooltip(
                Component.translatable("jei.hbm1201machine.transfer.missing"));
        }
        if (doTransfer) {
            Network.CHANNEL.sendToServer(
                new MachineFillPacket(container.containerId, recipe.getId(), 0));
            return null;
        }
        if (plan.needsFluid()) {
            // Items can be filled; the fluid still has to be added by hand. COSMETIC keeps the
            // button usable and only shows a tooltip.
            return new CosmeticTransferWarning(
                Component.translatable("jei.hbm1201machine.transfer.fluid_partial"));
        }
        return null;
    }
}
