package org.ffp.hbm1201nuclear.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;
import org.ffp.hbm1201nuclear.common.init.ModItems;
import org.ffp.hbm1201nuclear.common.menu.ComponentNukeMenu;
import org.ffp.hbm1201nuclear.common.nuke.ComponentNukeSpec;

/**
 * Schematic GUI of the classic component-filling warheads. The background sheets and every
 * component highlight are the old 1.7.10 blits, including the large blue info icon from
 * {@code gui_utility.png}.
 *
 * <p>One class renders all five because the overlay positions are per-bomb data, selected from the
 * spec id.</p>
 */
public class ComponentNukeScreen extends AbstractContainerScreen<ComponentNukeMenu> {

    private static final String GUI = "hbm1201machine:textures/gui/weapon/";
    private static final ResourceLocation UTILITY =
        new ResourceLocation("hbm1201machine:textures/gui/gui_utility.png");

    public ComponentNukeScreen(ComponentNukeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        ComponentNukeSpec spec = menu.spec();
        this.imageWidth = spec.guiWidth();
        this.imageHeight = spec.guiHeight();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ComponentNukeSpec spec = menu.spec();
        ResourceLocation texture = texture(spec);
        graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        switch (spec.id()) {
            case "nuke_gadget", "nuke_man" -> gadgetManOverlays(graphics, texture);
            case "nuke_mike" -> mikeOverlays(graphics, texture);
            case "nuke_fleija" -> fleijaOverlays(graphics, texture);
            case "nuke_solinium" -> soliniumOverlays(graphics, texture);
            default -> { }
        }
    }

    /** Old {@code GUINukeGadget}/{@code GUINukeMan}: four lens highlights plus the armed tick. */
    private void gadgetManOverlays(GuiGraphics graphics, ResourceLocation texture) {
        if (is(1, ModItems.EARLY_EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 82, 19, 176, 0, 24, 24);
        }
        if (is(2, ModItems.EARLY_EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 106, 19, 200, 0, 24, 24);
        }
        if (is(3, ModItems.EARLY_EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 82, 43, 176, 24, 24, 24);
        }
        if (is(4, ModItems.EARLY_EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 106, 43, 200, 24, 24, 24);
        }
        if (menu.isReady()) {
            blit(graphics, texture, 134, 35, 176, 48, 16, 16);
        }
        blit(graphics, UTILITY, -16, 16, 8, 0, 16, 16);
    }

    /** Old {@code GUINukeMike}: lens highlights, the detonation tick and the deuterium stage. */
    private void mikeOverlays(GuiGraphics graphics, ResourceLocation texture) {
        if (menu.isFilled()) {
            blit(graphics, texture, 5, 35, 177, 19, 16, 16);
        } else if (menu.isReady()) {
            blit(graphics, texture, 5, 35, 177, 1, 16, 16);
        }
        if (is(5, ModItems.MIKE_CORE)) {
            blit(graphics, texture, 75, 25, 176, 49, 80, 36);
        }
        if (is(6, ModItems.MIKE_DEUT)) {
            blit(graphics, texture, 79, 30, 180, 88, 58, 26);
        }
        if (is(7, ModItems.MIKE_COOLING_UNIT)) {
            blit(graphics, texture, 140, 30, 240, 88, 12, 26);
        }
        if (is(0, ModItems.EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 24, 20, 209, 1, 23, 23);
        }
        if (is(2, ModItems.EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 47, 20, 232, 1, 23, 23);
        }
        if (is(1, ModItems.EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 24, 43, 209, 24, 23, 23);
        }
        if (is(3, ModItems.EXPLOSIVE_LENSES)) {
            blit(graphics, texture, 47, 43, 232, 24, 23, 23);
        }
        blit(graphics, UTILITY, -16, 16, 8, 0, 16, 16);
    }

    /** Old {@code GUINukeFleija}: two side igniters, three propellant charges, six core charges. */
    private void fleijaOverlays(GuiGraphics graphics, ResourceLocation texture) {
        if (is(0, ModItems.FLEIJA_IGNITER)) blit(graphics, texture, 7, 88, 176, 0, 30, 20);
        if (is(1, ModItems.FLEIJA_IGNITER)) blit(graphics, texture, 139, 88, 206, 0, 30, 20);
        if (is(2, ModItems.FLEIJA_PROPELLANT)) blit(graphics, texture, 57, 77, 176, 62, 18, 14);
        if (is(3, ModItems.FLEIJA_PROPELLANT)) blit(graphics, texture, 57, 91, 176, 76, 18, 14);
        if (is(4, ModItems.FLEIJA_PROPELLANT)) blit(graphics, texture, 57, 105, 176, 90, 18, 14);
        if (is(5, ModItems.FLEIJA_CORE)) blit(graphics, texture, 85, 77, 176, 20, 18, 15);
        if (is(6, ModItems.FLEIJA_CORE)) blit(graphics, texture, 103, 77, 194, 20, 18, 15);
        if (is(7, ModItems.FLEIJA_CORE)) blit(graphics, texture, 85, 92, 176, 35, 18, 12);
        if (is(8, ModItems.FLEIJA_CORE)) blit(graphics, texture, 103, 92, 194, 35, 18, 12);
        if (is(9, ModItems.FLEIJA_CORE)) blit(graphics, texture, 85, 104, 176, 47, 18, 15);
        if (is(10, ModItems.FLEIJA_CORE)) blit(graphics, texture, 103, 104, 194, 47, 18, 15);
    }

    /** Old {@code GUINukeSolinium}: four igniter/charge pairs and the core, plus the armed tick. */
    private void soliniumOverlays(GuiGraphics graphics, ResourceLocation texture) {
        if (is(0, ModItems.SOLINIUM_IGNITER)) blit(graphics, texture, 24, 84, 0, 222, 22, 14);
        if (is(1, ModItems.SOLINIUM_PROPELLANT)) blit(graphics, texture, 46, 84, 22, 222, 18, 14);
        if (is(2, ModItems.SOLINIUM_PROPELLANT)) blit(graphics, texture, 76, 84, 52, 222, 18, 14);
        if (is(3, ModItems.SOLINIUM_IGNITER)) blit(graphics, texture, 94, 84, 70, 222, 22, 14);
        if (is(4, ModItems.SOLINIUM_CORE)) blit(graphics, texture, 64, 84, 40, 222, 12, 28);
        if (is(5, ModItems.SOLINIUM_IGNITER)) blit(graphics, texture, 24, 98, 0, 236, 22, 14);
        if (is(6, ModItems.SOLINIUM_PROPELLANT)) blit(graphics, texture, 46, 98, 22, 236, 18, 14);
        if (is(7, ModItems.SOLINIUM_PROPELLANT)) blit(graphics, texture, 76, 98, 52, 236, 18, 14);
        if (is(8, ModItems.SOLINIUM_IGNITER)) blit(graphics, texture, 94, 98, 70, 236, 22, 14);
        if (menu.isReady()) {
            blit(graphics, texture, 134, 90, 176, 0, 16, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = font.width(title);
        int titleY = "nuke_mike".equals(menu.spec().id()) ? 4 : 6;
        graphics.drawString(font, title, imageWidth / 2 - titleWidth / 2, titleY, 4210752, false);
        graphics.drawString(font, playerInventoryTitle,
            8, imageHeight - 96 + 2, 4210752, false);
    }

    private boolean is(int slot, RegistryObject<? extends Item> item) {
        return menu.slotItem(slot).is(item.get());
    }

    private void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                      int u, int v, int width, int height) {
        graphics.blit(texture, leftPos + x, topPos + y, u, v, width, height);
    }

    private static ResourceLocation texture(ComponentNukeSpec spec) {
        String file = switch (spec.id()) {
            case "nuke_gadget" -> "gadget_schematic.png";
            case "nuke_man" -> "fatman_schematic.png";
            case "nuke_mike" -> "ivy_mike_schematic.png";
            case "nuke_fleija" -> "fleija_schematic.png";
            case "nuke_solinium" -> "solinium_schematic.png";
            default -> "bombGeneric.png";
        };
        return new ResourceLocation(GUI + file);
    }
}
