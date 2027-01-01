package org.ffp.hbm1201machine.common.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.network.PacketDistributor;
import com.fireflytech.core.api.recipe.ModuleSelection;
import com.fireflytech.core.api.recipe.RecipeCatalog;
import com.fireflytech.core.api.recipe.RecipeSelectionMode;
import com.fireflytech.core.common.network.Network;
import org.ffp.hbm1201machine.common.menu.AssemblyMachineMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalFactoryMenu;
import org.ffp.hbm1201machine.common.menu.ChemicalPlantMenu;
import org.ffp.hbm1201machine.common.menu.CrucibleMenu;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Server side of the W1.2 catalog/selection packets. */
public final class RecipeCatalogServerHandler {

    private RecipeCatalogServerHandler() {}

    public static void handleRequest(@Nullable ServerPlayer player, int containerId) {
        if (player == null || player.containerMenu.containerId != containerId) return;
        AbstractContainerMenu menu = player.containerMenu;
        if (menu instanceof ChemicalPlantMenu plant) {
            RecipeCatalog catalog = plant.buildCatalog();
            send(player, new RecipeCatalogPacket(containerId, catalog,
                List.of(plant.selection())));
        } else if (menu instanceof AssemblyMachineMenu assembler) {
            RecipeCatalog catalog = assembler.buildCatalog();
            send(player, new RecipeCatalogPacket(containerId, catalog,
                List.of(assembler.selection())));
        } else if (menu instanceof ChemicalFactoryMenu factory) {
            RecipeCatalog catalog = factory.buildCatalog();
            List<ModuleSelection> selections = new ArrayList<>(4);
            for (int module = 0; module < 4; module++) selections.add(factory.selection(module));
            send(player, new RecipeCatalogPacket(containerId, catalog, selections));
        } else if (menu instanceof CrucibleMenu crucible) {
            send(player, new RecipeCatalogPacket(containerId, crucible.buildCatalog(),
                List.of(crucible.selection())));
            // F9: seed the segmented gauges / recipe preview immediately on open.
            crucible.sendContents(player);
        }
    }

    public static void handleSelect(@Nullable ServerPlayer player, RecipeSelectPacket msg) {
        if (player == null || player.containerMenu.containerId != msg.containerId()) return;
        AbstractContainerMenu menu = player.containerMenu;
        boolean accepted = false;
        ModuleSelection selection = null;

        if (menu instanceof ChemicalPlantMenu plant) {
            if (msg.module() == 0) {
                if (msg.mode() == RecipeSelectionMode.FIRST_MATCH || msg.recipeId() == null) {
                    accepted = plant.selectAuto();
                } else if (msg.mode() == RecipeSelectionMode.LOCKED) {
                    accepted = plant.selectRecipe(msg.recipeId());
                }
            }
            selection = plant.selection();
        } else if (menu instanceof AssemblyMachineMenu assembler) {
            if (msg.module() == 0) {
                if (msg.mode() == RecipeSelectionMode.FIRST_MATCH || msg.recipeId() == null) {
                    accepted = assembler.selectAuto();
                } else if (msg.mode() == RecipeSelectionMode.LOCKED) {
                    accepted = assembler.selectRecipe(msg.recipeId());
                }
            }
            selection = assembler.selection();
        } else if (menu instanceof ChemicalFactoryMenu factory) {
            int module = msg.module();
            if (module >= 0 && module < 4) {
                if (msg.mode() == RecipeSelectionMode.FIRST_MATCH || msg.recipeId() == null) {
                    accepted = factory.selectAuto(module);
                } else if (msg.mode() == RecipeSelectionMode.LOCKED) {
                    accepted = factory.selectRecipe(module, msg.recipeId());
                }
            }
            selection = factory.selection(module >= 0 && module < 4 ? module : 0);
        } else if (menu instanceof CrucibleMenu crucible) {
            if (msg.module() == 0) {
                if (msg.mode() == RecipeSelectionMode.FIRST_MATCH || msg.recipeId() == null) {
                    accepted = crucible.selectAuto();
                } else if (msg.mode() == RecipeSelectionMode.LOCKED) {
                    accepted = crucible.selectRecipe(msg.recipeId());
                }
            }
            selection = crucible.selection();
        }

        if (selection != null) {
            send(player, new RecipeSelectionAckPacket(msg.containerId(), selection.module(),
                selection.recipeId(), selection.mode(), accepted));
        }
    }

    private static void send(ServerPlayer player, Object packet) {
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
