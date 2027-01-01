package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.RbmkControlMenu;

/** Old {@code gui_rbmk_control.png}: level presets, colour groups and the rod-level bar. */
public class RbmkControlScreen extends BaseScreen<RbmkControlMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_control.png");
    private static final int LEVEL_X = 118;
    private static final int LEVEL_Y = 26;
    private static final int LEVEL_W = 30;
    private static final int LEVEL_H = 10;
    private static final int COLOR_X = 28;
    private static final int COLOR_Y = 26;
    private static final int COLOR_W = 12;
    private static final int COLOR_H = 10;
    private static final int[] LEVEL_BUTTONS = {
        RbmkControlMenu.BUTTON_WITHDRAW,
        RbmkControlMenu.BUTTON_QUARTER,
        RbmkControlMenu.BUTTON_HALF,
        RbmkControlMenu.BUTTON_THREE_QUARTER,
        RbmkControlMenu.BUTTON_INSERT
    };

    public RbmkControlScreen(RbmkControlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int height = Math.max(0, Math.min(56, menu.insertion() * 56 / 1000));
        if (height > 0) {
            blit(graphics, TEXTURE, leftPos + 75, topPos + 29,
                176, 56 - height, 8, height);
        }

        int color = menu.color();
        if (color >= 0 && color <= 4) {
            blit(graphics, TEXTURE, leftPos + COLOR_X,
                topPos + COLOR_Y + color * 11, 184, color * 10, COLOR_W, COLOR_H);
        }

        // Old rods expose a powered state; the port's rods are passive, show the empty icon.
        blit(graphics, TEXTURE, leftPos + 87, topPos + 21, 196, 0, 16, 16);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 71, topPos + 29, 16, 56)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                "Level: " + (100 - menu.insertion() / 10) + "%"));
            return;
        }
        for (int i = 0; i < 5; i++) {
            if (inside(mouseX, mouseY, leftPos + LEVEL_X,
                topPos + LEVEL_Y + i * 11, LEVEL_W, LEVEL_H)) {
                tooltip(graphics, mouseX, mouseY, Component.literal(
                    "Control rod level: " + (100 - i * 25) + "%"));
                return;
            }
        }
        for (int color = 0; color < 5; color++) {
            if (inside(mouseX, mouseY, leftPos + COLOR_X,
                topPos + COLOR_Y + color * 11, COLOR_W, COLOR_H)) {
                tooltip(graphics, mouseX, mouseY, Component.literal(
                    switch (color) {
                        case 0 -> "Red Group";
                        case 1 -> "Yellow Group";
                        case 2 -> "Green Group";
                        case 3 -> "Blue Group";
                        default -> "Purple Group";
                    }));
                return;
            }
        }
        if (inside(mouseX, mouseY, leftPos + 87, topPos + 21, 16, 16)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.rbmk_control.heat_flux", menu.heat(), String.format("%.2f", menu.flux() / 100.0D)));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            for (int i = 0; i < 5; i++) {
                if (inside(mouseX, mouseY, leftPos + LEVEL_X,
                    topPos + LEVEL_Y + i * 11, LEVEL_W, LEVEL_H)) {
                    click(LEVEL_BUTTONS[i]);
                    return true;
                }
            }
            for (int color = 0; color < 5; color++) {
                if (inside(mouseX, mouseY, leftPos + COLOR_X,
                    topPos + COLOR_Y + color * 11, COLOR_W, COLOR_H)) {
                    click(RbmkControlMenu.BUTTON_COLOR_BASE + color);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(int id) {
        playButtonClick();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y,
                           int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
