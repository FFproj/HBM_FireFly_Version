package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.MicrowaveBehavior;
import org.ffp.hbm1201machine.common.menu.MicrowaveMenu;

/** Microwave, old {@code gui_microwave.png} panel (176x168). */
public class MicrowaveScreen extends BaseScreen<MicrowaveMenu> {

    public MicrowaveScreen(MicrowaveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.MICROWAVE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long power = menu.power();
        if (power > 0) {
            int fill = (int) Math.min(34L, power * 34L / MicrowaveBehavior.CAPACITY);
            blit(graphics, background, leftPos + 8, topPos + 51 - fill, 176, 34 - fill, 16, fill);
        }
        int progress = menu.time() * 23 / MicrowaveBehavior.MAX_TIME;
        if (progress > 0) {
            blit(graphics, background, leftPos + 104, topPos + 34, 192, 0, Math.min(progress, 22), 16);
        }
        int speedFill = menu.speed() * 34 / MicrowaveBehavior.MAX_SPEED;
        if (speedFill > 0) {
            blit(graphics, background, leftPos + 62, topPos + 60 - speedFill, 214, 34 - speedFill,
                4, speedFill);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(8, 17, 16, 34, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + MicrowaveBehavior.CAPACITY + " FE"));
        }
        if (isHovering(43, 25, 18, 18, mouseX, mouseY)
            || isHovering(43, 43, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(menu.speed() >= MicrowaveBehavior.MAX_SPEED ? "gui.hbm1201machine.microwave.speed_danger" : "gui.hbm1201machine.microwave.speed", menu.speed()));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(43, 25, 18, 18, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    MicrowaveMenu.BUTTON_SPEED_UP);
                return true;
            }
            if (isHovering(43, 43, 18, 18, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    MicrowaveMenu.BUTTON_SPEED_DOWN);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
