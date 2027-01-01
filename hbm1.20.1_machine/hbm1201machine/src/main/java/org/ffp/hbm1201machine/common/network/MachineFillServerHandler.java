package org.ffp.hbm1201machine.common.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Recipe;
import org.ffp.hbm1201machine.common.machine.behavior.AssemblyMachineBehavior;
import org.ffp.hbm1201machine.common.machine.behavior.PrecAssBehavior;
import org.ffp.hbm1201machine.common.menu.AssemblyFactoryMenu;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.menu.PrecAssMenu;
import org.ffp.hbm1201machine.common.menu.SolderingStationMenu;
import org.ffp.hbm1201machine.common.recipe.AnvilSmithingRecipe;
import org.ffp.hbm1201machine.common.recipe.AssemblyRecipe;
import org.ffp.hbm1201machine.common.recipe.ChemicalPlantRecipe;
import org.ffp.hbm1201machine.common.recipe.PrecAssRecipe;
import org.ffp.hbm1201machine.common.recipe.SolderingRecipe;
import org.ffp.hbm1201nuclear.common.menu.AnvilMenu;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server side of {@link MachineFillPacket}: resolves the recipe again (never trusts item lists
 * from the client) and moves the required items from the player inventory into the machine.
 */
public final class MachineFillServerHandler {

    private MachineFillServerHandler() {
    }

    public static void handleFill(@Nullable ServerPlayer player, MachineFillPacket msg) {
        if (player == null || player.containerMenu.containerId != msg.containerId()) return;
        AbstractContainerMenu menu = player.containerMenu;
        Recipe<?> found = player.serverLevel().getRecipeManager()
            .byKey(msg.recipeId()).orElse(null);
        if (found == null) return;
        if (menu instanceof AssemblyMachineMenu && found instanceof AssemblyRecipe recipe) {
            fill(menu, MachineFillSpecs.assembly(recipe).specs(),
                AssemblyMachineBehavior.INPUT_START, AssemblyMachineBehavior.INPUT_COUNT,
                AssemblyMachineMenu.MACHINE_SLOTS);
        } else if (menu instanceof PrecAssMenu && found instanceof PrecAssRecipe recipe) {
            fill(menu, MachineFillSpecs.precass(recipe).specs(),
                PrecAssBehavior.INPUT_START, PrecAssBehavior.INPUT_COUNT,
                PrecAssMenu.MACHINE_SLOTS);
        } else if (menu instanceof SolderingStationMenu && found instanceof SolderingRecipe recipe) {
            fill(menu, MachineFillSpecs.soldering(recipe).specs(), 0, 6,
                SolderingStationMenu.MACHINE_SLOTS);
        } else if (menu instanceof ChemicalPlantMenu
                && found instanceof ChemicalPlantRecipe recipe) {
            fill(menu, MachineFillSpecs.chemicalPlant(recipe).specs(), 4, 3,
                ChemicalPlantMenu.MENU_MACHINE_SLOTS);
        } else if (menu instanceof AnvilMenu anvil && found instanceof AnvilSmithingRecipe recipe) {
            if (fill(anvil, MachineFillSpecs.anvilSmithing(recipe).specs(), 0, 2, 3)) {
                anvil.refreshResult();
            }
        } else if (menu instanceof AssemblyFactoryMenu
                && found instanceof AssemblyRecipe recipe) {
            int module = Math.max(0, Math.min(3, msg.module()));
            fill(menu, MachineFillSpecs.assembly(recipe).specs(),
                5 + 14 * module, 12, AssemblyFactoryMenu.MACHINE_SLOTS);
        } else if (menu instanceof ChemicalFactoryMenu
                && found instanceof ChemicalPlantRecipe recipe) {
            int module = Math.max(0, Math.min(3, msg.module()));
            fill(menu, MachineFillSpecs.chemicalPlant(recipe).specs(),
                5 + 7 * module, 3, ChemicalFactoryMenu.MENU_MACHINE_SLOTS);
        }
    }

    private static boolean fill(AbstractContainerMenu menu, @Nullable List<MachineFillLogic.Spec> specs,
                                int inputStart, int inputCount, int inventoryStart) {
        if (specs == null) return false;
        List<Slot> craft = menu.slots.subList(inputStart, inputStart + inputCount);
        List<Slot> inventory = menu.slots.subList(inventoryStart, inventoryStart + 36);
        if (!MachineFillLogic.fill(craft, inventory, specs, true)) return false;
        menu.broadcastChanges();
        return true;
    }
}
