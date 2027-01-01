package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkAutoloaderMenu;

/** Old {@code gui_autoloader.png}: 3x3 input/output grids and the enrichment threshold. */
public class RbmkAutoloaderScreen extends BaseScreen<RbmkAutoloaderMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/machine/gui_autoloader.png");
    private static final int LESS_X = 74;
    private static final int MORE_X = 90;
    private static final int BUTTON_Y = 36;
    private static final int BUTTON_SIZE = 12;

    public RbmkAutoloaderScreen(RbmkAutoloaderMenu menu, Inventory inventory,
                                Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 182;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        String cycle = menu.cycle() + "%";
        graphics.drawString(font, cycle,
            leftPos + (imageWidth - font.width(cycle)) / 2, topPos + 23,
            0x00FF00, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old GUIRBMKAutoloader uses a white title and the standard inventory label.
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6,
            0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            if (inside(mouseX, mouseY, leftPos + LESS_X)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    RbmkAutoloaderMenu.BUTTON_LESS);
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + MORE_X)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    RbmkAutoloaderMenu.BUTTON_MORE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + LESS_X)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rbmk_autoloader.lower"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + MORE_X)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rbmk_autoloader.raise"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + 70, topPos + 15, 36, 20)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.rbmk_autoloader.min", menu.cycle()));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x) {
        return inside(mouseX, mouseY, x, topPos + BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
