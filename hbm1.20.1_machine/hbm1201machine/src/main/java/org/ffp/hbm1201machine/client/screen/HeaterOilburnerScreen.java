package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.HeaterOilburnerMenu;

/** Liquid-fuel heater, old {@code gui_oilburner.png} 176x203. */
public class HeaterOilburnerScreen extends BaseScreen<HeaterOilburnerMenu> {

    private static final int TANK_X = 44;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int HEAT_X = 116;
    private static final int TOGGLE_X = 70;
    private static final int TOGGLE_Y = 54;
    private static final int TOGGLE_W = 35;
    private static final int TOGGLE_H = 14;

    public HeaterOilburnerScreen(HeaterOilburnerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.background = MachineGuiTextures.OILBURNER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fluid(), menu.amount(), menu.capacity());

        int heat = (int) Math.min(TANK_H, menu.heat() * TANK_H / Math.max(1, menu.maxHeat()));
        if (heat > 0) {
            blit(graphics, background, leftPos + HEAT_X, topPos + 69 - heat, 194, 52 - heat, 16, heat);
        }
        if (menu.isOn()) {
            blit(graphics, background, leftPos + TOGGLE_X, topPos + TOGGLE_Y, 210, 0, TOGGLE_W, TOGGLE_H);
            if (menu.amount() > 0 && menu.fluid() != null) {
                blit(graphics, background, leftPos + 79, topPos + 34, 176, 0, 18, 18);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component setting = Component.translatable("gui.hbm1201machine.heater_oilburner.rate", menu.setting());
        graphics.drawString(font, setting, 150 - font.width(setting), 17, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) {
                sendButton(HeaterOilburnerMenu.BUTTON_TOGGLE);
                return true;
            }
            if (isHovering(120, 14, 36, 14, mouseX, mouseY)) {
                sendButton(HeaterOilburnerMenu.BUTTON_SETTING);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendButton(int id) {
        playButtonClick();
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            if (menu.fluid() == null) {
                tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.empty"));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    new FluidStack(menu.fluid(), 1).getDisplayName(),
                    Component.literal(UnitFormat.mb(menu.amount()) + " / " + UnitFormat.mb(menu.capacity())
                        + ", " + menu.pressure() + " PU"));
            }
        }
        if (isHovering(HEAT_X, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(menu.heat() + " / " + menu.maxHeat() + " TU"));
        }
        if (isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(menu.isOn() ? "gui.hbm1201machine.heater_oilburner.turn_off"
                : "gui.hbm1201machine.heater_oilburner.turn_on"));
        }
        if (isHovering(120, 14, 36, 14, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.heater_oilburner.rate_hint"));
        }
    }
}
