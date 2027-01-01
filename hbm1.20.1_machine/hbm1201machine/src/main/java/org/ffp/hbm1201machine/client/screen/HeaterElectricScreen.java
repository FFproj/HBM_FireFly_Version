package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.HeaterElectricMenu;

/**
 * Electric heater. The old mod had no GUI for it (the setting was a screwdriver toggle), so this
 * screen reuses the old heat-exchanger panel: its two vertical gauges become the FE buffer (left,
 * battery fill art) and the heat buffer (right, heating-oven heat strip), and the two old text
 * fields become the setting controls (upper field +1, lower field -1). Clicks go through vanilla's
 * menu-button packet so only the server changes state.
 */
public class HeaterElectricScreen extends BaseScreen<HeaterElectricMenu> {

    private static final int ENERGY_X = 44;
    private static final int ENERGY_Y = 36;
    private static final int GAUGE_W = 16;
    private static final int GAUGE_H = 52;

    private static final int HEAT_X = 116;
    private static final int HEAT_Y = 36;

    private static final int UP_X = 70;
    private static final int UP_Y = 26;
    private static final int DOWN_X = 70;
    private static final int DOWN_Y = 44;
    private static final int FIELD_W = 36;
    private static final int FIELD_H = 18;

    private static final int STATUS_X = 8;
    private static final int STATUS_Y = 18;

    private static final int CENTER_X = 88;
    private static final int GLYPH_Y = 30;
    private static final int VALUE_Y = 62;

    public HeaterElectricScreen(HeaterElectricMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.HEATEX;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Old battery fill at (176,0) 52x52; old heating-oven heat strip at (176,0) 69x5.
        drawSheetGauge(graphics, MachineGuiTextures.BATTERY,
            leftPos + ENERGY_X, topPos + ENERGY_Y, GAUGE_W, GAUGE_H,
            176, 0, GAUGE_W, 52, menu.energy(), menu.maxEnergy());
        drawSheetGauge(graphics, MachineGuiTextures.HEATING_OVEN,
            leftPos + HEAT_X, topPos + HEAT_Y, GAUGE_W, GAUGE_H,
            176, 0, GAUGE_W, 5, menu.heat(), HeaterElectricMenu.HEAT_DISPLAY_MAX);

        drawInfoIcon(graphics, menu.isOn() ? INFO_GREEN_SMALL : WARN_RED_SMALL,
            leftPos + STATUS_X, topPos + STATUS_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        // Old text-field colour (0x00FF00) from GUIHeaterHeatex.
        int color = menu.isOn() ? 0x00FF00 : 0x808080;
        Component plus = Component.literal("+");
        Component minus = Component.literal("-");
        Component value = Component.literal(menu.setting() + "/" + menu.maxSetting());
        graphics.drawString(font, plus, CENTER_X - font.width(plus) / 2, GLYPH_Y, color, false);
        graphics.drawString(font, minus, CENTER_X - font.width(minus) / 2, GLYPH_Y + 18, color, false);
        graphics.drawString(font, value, CENTER_X - font.width(value) / 2, VALUE_Y, color, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(UP_X, UP_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
                sendButton(HeaterElectricMenu.BUTTON_SETTING_UP);
                return true;
            }
            if (isHovering(DOWN_X, DOWN_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
                sendButton(HeaterElectricMenu.BUTTON_SETTING_DOWN);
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
        if (isHovering(ENERGY_X, ENERGY_Y, GAUGE_W, GAUGE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy",
                    UnitFormat.fe(menu.energy()), UnitFormat.fe(menu.maxEnergy())));
        }
        if (isHovering(HEAT_X, HEAT_Y, GAUGE_W, GAUGE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.heat", UnitFormat.tu(menu.heat())));
        }
        if (isHovering(UP_X, UP_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.setting",
                    menu.setting(), menu.maxSetting()),
                Component.translatable("gui.hbm1201machine.setting.up"));
        }
        if (isHovering(DOWN_X, DOWN_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.setting",
                    menu.setting(), menu.maxSetting()),
                Component.translatable("gui.hbm1201machine.setting.down"));
        }
        if (isHovering(STATUS_X, STATUS_Y, 8, 8, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.heater.status",
                    Component.translatable(menu.isOn()
                        ? "gui.hbm1201machine.status.on"
                        : "gui.hbm1201machine.status.off")),
                Component.translatable("gui.hbm1201machine.heater.draw",
                    UnitFormat.fePerTick(menu.consumptionForDisplay())),
                Component.translatable("gui.hbm1201machine.heater.gen",
                    UnitFormat.tuPerTick(menu.heatGenForDisplay())));
        }
    }
}
