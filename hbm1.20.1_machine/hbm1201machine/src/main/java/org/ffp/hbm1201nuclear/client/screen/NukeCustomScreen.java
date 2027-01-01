package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201nuclear.common.config.NuclearConfig;
import org.ffp.hbm1201nuclear.common.menu.NukeCustomMenu;
import org.ffp.hbm1201nuclear.common.nuke.CustomNukeData;

import java.util.ArrayList;
import java.util.List;

/**
 * Old {@code GUINukeCustom} (176x222): the 9×3 rod grid plus the stage indicators on the right
 * edge of the schematic. Tooltips reproduce the old level/raw-vs-adjusted hints.
 */
public class NukeCustomScreen extends AbstractContainerScreen<NukeCustomMenu> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("hbm1201machine:textures/gui/weapon/gunbombschematic.png");

    /** Icon columns, in the old left-to-right stage order. */
    private static final int[] ICON_X = {16, 34, 52, 70, 88, 106, 124, 142};
    private static final int ICON_Y = 89;
    private static final int ICON_SIZE = 18;

    public NukeCustomScreen(NukeCustomMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        CustomNukeData.Stats stats = menu.stats();
        // One indicator for the stage that would fire; the salted marker is drawn separately.
        if (stats.euph() > 0) {
            icon(graphics, 7, 108);
        } else if (stats.sol() > 0) {
            icon(graphics, 6, 90);
        } else if (stats.schrab() > 0) {
            icon(graphics, 5, 90);
        } else if (stats.bale() > 0) {
            icon(graphics, 3, 54);
        } else if (stats.hydro() > 0) {
            icon(graphics, 2, 36);
        } else if (stats.nuke() > 0) {
            icon(graphics, 1, 18);
        } else if (stats.tnt() > 0) {
            icon(graphics, 0, 0);
        }

        if (stats.dirty() > 0 && stats.nuke() > 0 && stats.bale() == 0
            && stats.schrab() == 0 && stats.sol() == 0 && stats.euph() == 0) {
            icon(graphics, 4, 72);
        }
    }

    private void icon(GuiGraphics graphics, int index, int textureY) {
        graphics.blit(TEXTURE, leftPos + ICON_X[index], topPos + ICON_Y, 176, textureY,
            ICON_SIZE, ICON_SIZE);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 4210752,
            false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int localX = mouseX - leftPos;
        int localY = mouseY - topPos;
        if (localY >= ICON_Y && localY < ICON_Y + ICON_SIZE) {
            for (int index = 0; index < ICON_X.length; index++) {
                if (localX >= ICON_X[index] && localX < ICON_X[index] + ICON_SIZE) {
                    List<Component> lines = tooltip(index);
                    if (lines != null) {
                        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
                        return;
                    }
                }
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private List<Component> tooltip(int index) {
        CustomNukeData.Stats stats = menu.stats();
        List<Component> lines = new ArrayList<>();
        switch (index) {
            case 0 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.conventional",
                    (int) stats.tnt(), (int) stats.tntAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customTntRadius));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.n2_like"));
            }
            case 1 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.nuclear",
                    (int) stats.nuke(), (int) stats.nukeAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_tnt16"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customNukeRadius));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.has_fallout"));
            }
            case 2 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.thermonuclear",
                    (int) stats.hydro(), (int) stats.hydroAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_nuclear100"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customHydroRadius));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.salted_reduced"));
            }
            case 3 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.balefire",
                    (int) stats.bale(), (int) stats.baleAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_nuclear50"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customBaleRadius));
            }
            case 4 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.salted",
                    (int) stats.dirty(), (int) stats.dirtyAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.extends_fallout"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customDirtyRadius));
            }
            case 5 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.schrabidium",
                    (int) stats.schrab(), (int) stats.schrabAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_nuclear50"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customSchrabRadius));
            }
            case 6 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.solinium",
                    (int) stats.sol(), (int) stats.solAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_balefire25"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customSolRadius));
            }
            case 7 -> {
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.antimass",
                    (int) stats.euph(), (int) stats.euphAdj()));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.requires_schrab"));
                lines.add(Component.translatable("gui.hbm1201nuclear.nuke_custom.caps",
                    NuclearConfig.customEuphLevel));
            }
            default -> {
                return null;
            }
        }
        return lines;
    }
}
