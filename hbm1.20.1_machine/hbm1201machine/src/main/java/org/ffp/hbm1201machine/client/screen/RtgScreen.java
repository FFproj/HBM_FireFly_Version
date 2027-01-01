package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.RtgBehavior;
import org.ffp.hbm1201machine.common.menu.RtgMenu;

/** Old {@code GUIMachineRTG} (176x188): heat bar at x=124, power bar at x=146. */
public class RtgScreen extends BaseScreen<RtgMenu> {

    private static final int BAR_W = 16;
    private static final int BAR_BOTTOM = 61;
    private static final int BAR_H = 51;
    private static final int HEAT_X = 124;
    private static final int POWER_X = 146;

    public RtgScreen(RtgMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
        this.background = MachineGuiTextures.RTG;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int heat = Math.min(BAR_H, menu.heat() * BAR_H / RtgBehavior.MAX_HEAT);
        if (heat > 0) {
            blit(graphics, background, leftPos + HEAT_X, topPos + BAR_BOTTOM - heat,
                176, 10 + (BAR_H - heat), BAR_W, heat);
        }
        long max = Math.max(1L, menu.capacity());
        int power = (int) Math.min(BAR_H, menu.power() * BAR_H / max);
        if (power > 0) {
            blit(graphics, background, leftPos + POWER_X, topPos + BAR_BOTTOM - power,
                192, 10 + (BAR_H - power), BAR_W, power);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(HEAT_X, BAR_BOTTOM - BAR_H, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.heat", menu.heat() + " / " + RtgBehavior.MAX_HEAT));
        }
        if (isHovering(POWER_X, BAR_BOTTOM - BAR_H, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.power()) + " / " + UnitFormat.fe(menu.capacity())));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 13, 7, 0xA6B5AE, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
