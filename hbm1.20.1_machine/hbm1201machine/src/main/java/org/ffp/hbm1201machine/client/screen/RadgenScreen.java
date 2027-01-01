package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.machine.behavior.RadgenBehavior;
import org.ffp.hbm1201machine.common.menu.RadgenMenu;

/**
 * RTG generator, old {@code gui_radgen.png} (176x184): 12 queue bars at (66,19 + 5i) up to
 * 44x3 and the power bar at (64,83) 48x4.
 */
public class RadgenScreen extends BaseScreen<RadgenMenu> {

    public RadgenScreen(RadgenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.background = MachineGuiTextures.RADGEN;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < RadgenBehavior.QUEUES; i++) {
            int max = menu.maxProgress(i);
            if (max <= 0) continue;
            int fill = menu.progress(i) * 44 / max;
            if (fill <= 0) continue;
            graphics.blit(background, leftPos + 66, topPos + 19 + i * 5, fill, 3,
                176, 0, fill, 3, 256, 256);
        }
        int power = (int) (menu.power() * 48 / RadgenBehavior.MAX_POWER);
        if (power > 0) {
            graphics.blit(background, leftPos + 64, topPos + 83, power, 4,
                176, 3, power, 4, 256, 256);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(64, 83, 48, 4, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.power(), RadgenBehavior.MAX_POWER + " FE"));
        }
    }
}
