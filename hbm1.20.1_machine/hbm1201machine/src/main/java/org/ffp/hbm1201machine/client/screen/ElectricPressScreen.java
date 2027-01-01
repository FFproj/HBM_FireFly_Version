package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.ElectricPressBehavior;
import org.ffp.hbm1201machine.common.menu.ElectricPressMenu;

/** Electric press, old {@code gui_electric_press.png} panel (176x186). */
public class ElectricPressScreen extends BaseScreen<ElectricPressMenu> {

    private static final int ENERGY_X = 17;
    private static final int ENERGY_BOTTOM = 69;
    private static final int ENERGY_H = 52;

    public ElectricPressScreen(ElectricPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.EPRESS;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long max = ElectricPressBehavior.CAPACITY;
        int energy = (int) Math.min(ENERGY_H, menu.energy() * ENERGY_H / max);
        if (energy > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_BOTTOM - energy,
                176, ENERGY_H - energy, 16, energy);
        }
        int press = menu.press() * 16 / ElectricPressBehavior.MAX_PRESS;
        if (press > 0) {
            blit(graphics, background, leftPos + 79, topPos + 35, 192, 0, 18, press);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_BOTTOM - ENERGY_H, 16, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(ElectricPressBehavior.CAPACITY)));
        }
    }
}
