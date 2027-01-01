package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.menu.HeaterOvenMenu;

/** Solid-fuel oven, old {@code gui_heating_oven.png} layout (same frame as the firebox). */
public class HeaterOvenScreen extends BaseScreen<HeaterOvenMenu> {

    public HeaterOvenScreen(HeaterOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.HEATING_OVEN;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int heatWidth = 69 * (int) Math.min(menu.maxHeat(), menu.heat()) / menu.maxHeat();
        if (heatWidth > 0) blit(graphics, background, leftPos + 81, topPos + 28, 176, 0, heatWidth, 5);
        int burnWidth = 70 * Math.min(menu.burnTime(), menu.maxBurnTime()) / menu.maxBurnTime();
        if (burnWidth > 0) blit(graphics, background, leftPos + 81, topPos + 37, 176, 5, burnWidth, 5);
        if (menu.isOn()) blit(graphics, background, leftPos + 25, topPos + 26, 176, 10, 18, 18);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(80, 27, 71, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.heat() + " / " + menu.maxHeat() + " TU"));
        }
        if (isHovering(80, 36, 71, 7, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.burnHeat() + " TU/t"), Component.literal(menu.burnTime() / 20 + "s"));
        }
    }
}
