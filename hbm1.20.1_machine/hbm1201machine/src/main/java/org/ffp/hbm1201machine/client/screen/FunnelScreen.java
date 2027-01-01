package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.FunnelMenu;

/** Combinator funnel, old {@code gui_funnel.png} panel (176x168). */
public class FunnelScreen extends BaseScreen<FunnelMenu> {

    private static final int MODE_BUTTON_X = 159;
    private static final int MODE_BUTTON_Y = 73;

    public FunnelScreen(FunnelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.FUNNEL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        blit(graphics, background, leftPos + MODE_BUTTON_X, topPos + MODE_BUTTON_Y,
            176, menu.mode() * 10, 10, 10);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(MODE_BUTTON_X, MODE_BUTTON_Y, 10, 10, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                "gui.hbm1201machine.funnel.mode", Component.translatable(modeKey(menu.mode()))));
        }
    }

    private static String modeKey(int mode) {
        return switch (mode) {
            case 1 -> "gui.hbm1201machine.funnel.mode.3x3";
            case 2 -> "gui.hbm1201machine.funnel.mode.2x2";
            default -> "gui.hbm1201machine.funnel.mode.all";
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(MODE_BUTTON_X, MODE_BUTTON_Y, 10, 10, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                FunnelMenu.BUTTON_TOGGLE_MODE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
