package org.ffp.hbm1201machine.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import com.fireflytech.core.api.recipe.ModuleSelection;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.ffp.hbm1201machine.common.network.CrucibleContentsPacket;
import org.ffp.hbm1201machine.common.network.RecipeCatalogPacket;
import org.ffp.hbm1201machine.common.network.RecipeSelectionAckPacket;

/** Client-only storage of the catalog on the currently open machine menu. */
public final class RecipeCatalogClientHandler {

    private RecipeCatalogClientHandler() {}

    public static void handleCatalog(RecipeCatalogPacket msg) {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu.containerId != msg.containerId()) return;
        if (player.containerMenu instanceof ChemicalPlantMenu plant) {
            plant.setCatalog(msg.catalog(), msg.selections());
        } else if (player.containerMenu instanceof AssemblyMachineMenu assembler) {
            assembler.setCatalog(msg.catalog(), msg.selections());
        } else if (player.containerMenu instanceof ChemicalFactoryMenu factory) {
            factory.setCatalog(msg.catalog(), msg.selections());
        } else if (player.containerMenu instanceof CrucibleMenu crucible) {
            crucible.setCatalog(msg.catalog(), msg.selections());
        }
    }

    /** F9: live molten contents for the crucible gauges and the recipe preview. */
    public static void handleContents(CrucibleContentsPacket msg) {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu.containerId != msg.containerId()) return;
        if (player.containerMenu instanceof CrucibleMenu crucible) {
            crucible.setContents(msg.recipe(), msg.waste(), msg.craftable());
        }
    }

    public static void handleAck(RecipeSelectionAckPacket msg) {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu.containerId != msg.containerId()) return;
        ModuleSelection selection = new ModuleSelection(msg.module(), msg.mode(), msg.recipeId());
        if (player.containerMenu instanceof ChemicalPlantMenu plant) {
            plant.updateSelection(selection);
        } else if (player.containerMenu instanceof AssemblyMachineMenu assembler) {
            assembler.updateSelection(selection);
        } else if (player.containerMenu instanceof ChemicalFactoryMenu factory) {
            factory.updateSelection(selection);
        } else if (player.containerMenu instanceof CrucibleMenu crucible) {
            crucible.updateSelection(selection);
        }
    }
}
