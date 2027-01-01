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
 * JEI fill for multi-module machines (assembly factory / chemical factory): the player picks a
 * module implicitly — a module locked to this recipe wins, otherwise the first empty module is
 * used. The packet carries the chosen module so the server fills the same one.
 */
public final class ModuleFillTransferHandler<C extends AbstractContainerMenu, R extends Recipe<?>>
        implements IRecipeTransferHandler<C, R> {

    @FunctionalInterface
    public interface SpecSource<C, R> {
        @Nullable
        MachineFillSpecs.FillPlan specs(C menu, R recipe);
    }

    @FunctionalInterface
    public interface ModulePicker<C, R> {
        int pick(C menu, R recipe);
    }

    @FunctionalInterface
    public interface SlotRange {
        /** Returns {@code {start, count}} of the module's item input slots (menu indices). */
        int[] range(int module);
    }

    private final IRecipeTransferHandlerHelper helper;
    private final Class<C> containerClass;
    private final MenuType<C> menuType;
    private final RecipeType<R> recipeType;
    private final int moduleCount;
    private final ModulePicker<C, R> picker;
    private final SlotRange range;
    private final int inventoryStart;
    private final SpecSource<C, R> source;

    public ModuleFillTransferHandler(IRecipeTransferHandlerHelper helper, Class<C> containerClass,
                                     MenuType<C> menuType, RecipeType<R> recipeType,
                                     int moduleCount, ModulePicker<C, R> picker,
                                     SlotRange range, int inventoryStart,
                                     SpecSource<C, R> source) {
        this.helper = helper;
        this.containerClass = containerClass;
        this.menuType = menuType;
        this.recipeType = recipeType;
        this.moduleCount = moduleCount;
        this.picker = picker;
        this.range = range;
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
        int module = Math.max(0, Math.min(moduleCount - 1, picker.pick(container, recipe)));
        int[] slots = range.range(module);
        List<Slot> craft = container.slots.subList(slots[0], slots[0] + slots[1]);
        List<Slot> inventory = container.slots.subList(inventoryStart, inventoryStart + 36);
        if (!MachineFillLogic.fill(craft, inventory, plan.specs(), false)) {
            return helper.createUserErrorWithTooltip(
                Component.translatable("jei.hbm1201machine.transfer.missing"));
        }
        if (doTransfer) {
            Network.CHANNEL.sendToServer(
                new MachineFillPacket(container.containerId, recipe.getId(), module));
            return null;
        }
        if (plan.needsFluid()) {
            return new CosmeticTransferWarning(
                Component.translatable("jei.hbm1201machine.transfer.fluid_partial"));
        }
        return null;
    }
}
