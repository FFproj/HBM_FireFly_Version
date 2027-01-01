package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.MachinePressMenu;

/** Solid-fuel press, old {@code gui_press.png} panel (176x214). */
public class MachinePressScreen extends BaseScreen<MachinePressMenu> {

    private static final int PRESS_X = 79;
    private static final int PRESS_Y = 35;
    private static final int PRESS_H = 16;

    public MachinePressScreen(MachinePressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 202;
        this.background = MachineGuiTextures.PRESS;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.burnTime() >= 20) {
            blit(graphics, background, leftPos + 27, topPos + 36, 0, 202, 14, 14);
        }
        int press = menu.press() * PRESS_H / 200;
        if (press > 0) {
            blit(graphics, background, leftPos + PRESS_X, topPos + PRESS_Y, 14, 202, 18, press);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(25, 16, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.machine_press.speed",
                menu.speed() * 100 / 400));
        }
        if (isHovering(25, 34, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.machine_press.operations_left",
                menu.burnTime() / 200));
        }
    }
}
