package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkFuelMenu;

/** Old {@code gui_rbmk_element.png}: depletion and xenon bars around the fuel slot. */
public class RbmkFuelScreen extends BaseScreen<RbmkFuelMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_element.png");
    private static final int DEPLETION_X = 34;
    private static final int DEPLETION_Y = 21;
    private static final int DEPLETION_H = 67;
    private static final int XENON_X = 126;
    private static final int XENON_BOTTOM = 82;
    private static final int XENON_W = 14;
    private static final int XENON_H = 58;

    public RbmkFuelScreen(RbmkFuelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.hasRod()) {
            blit(graphics, TEXTURE, leftPos + DEPLETION_X, topPos + DEPLETION_Y,
                176, 0, 18, DEPLETION_H);
            int depleted = Math.max(0, Math.min(DEPLETION_H,
                menu.depletion() * DEPLETION_H / 1000));
            if (depleted > 0) {
                blit(graphics, TEXTURE, leftPos + DEPLETION_X, topPos + DEPLETION_Y,
                    194, 0, 18, depleted);
            }

            int xenon = Math.max(0, Math.min(XENON_H,
                menu.poison() * XENON_H / 1000));
            if (xenon > 0) {
                blit(graphics, TEXTURE, leftPos + XENON_X,
                    topPos + XENON_BOTTOM - xenon, 212, XENON_H - xenon,
                    XENON_W, xenon);
            }
        }

        if (menu.hull() > 1000) {
            drawInfoIcon(graphics, WARN_RED_LARGE, leftPos - 16, topPos + 20);
        }
        if (menu.hull() > 200) {
            drawInfoIcon(graphics, WARN_YELLOW_LARGE, leftPos - 16, topPos + 36);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.hull() > 1000 && inside(mouseX, mouseY, leftPos - 16,
            topPos + 20, 16, 16)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rbmk_fuel.hot1000_1"),
                Component.translatable("gui.hbm1201machine.rbmk_fuel.hot1000_2"));
            return;
        }
        if (menu.hull() > 200 && inside(mouseX, mouseY, leftPos - 16,
            topPos + 36, 16, 16)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rbmk_fuel.hot200_1"),
                Component.translatable("gui.hbm1201machine.rbmk_fuel.hot200_2"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + DEPLETION_X, topPos + DEPLETION_Y,
            18, DEPLETION_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Depletion: " + String.format("%.1f", menu.depletion() / 10.0D) + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + XENON_X, topPos + XENON_BOTTOM - XENON_H,
            XENON_W, XENON_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Xenon poison: " + String.format("%.1f", menu.poison() / 10.0D) + "%"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 70, topPos + 15, 32, 28)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Heat: " + menu.heat() + "°C   Flux: "
                    + String.format("%.2f", menu.flux() / 100.0D)));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
