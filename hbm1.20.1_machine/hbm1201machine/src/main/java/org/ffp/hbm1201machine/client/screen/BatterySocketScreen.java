package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.BatterySocketMenu;

/** Old {@code GUIBatterySocket} (176x181): item charge bar and the low/high mode buttons. */
public class BatterySocketScreen extends BaseScreen<BatterySocketMenu> {

    private static final int BAR_X = 62;
    private static final int BAR_BOTTOM = 69;
    private static final int BAR_W = 34;
    private static final int BAR_H = 52;
    private static final int LOW_X = 106;
    private static final int LOW_Y = 16;
    private static final int HIGH_X = 106;
    private static final int HIGH_Y = 52;
    private static final int BUTTON = 18;

    public BatterySocketScreen(BatterySocketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 181;
        this.background = MachineGuiTextures.BATTERY_SOCKET;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int max = Math.max(1, menu.maxCharge());
        int fill = Math.min(BAR_H, menu.charge() * BAR_H / max);
        if (fill > 0) {
            blit(graphics, background, leftPos + BAR_X, topPos + BAR_BOTTOM - fill,
                176, 52 - fill, BAR_W, fill);
        }
        blit(graphics, background, leftPos + LOW_X, topPos + LOW_Y,
            176, 52 + menu.redLow() * 18, BUTTON, BUTTON);
        blit(graphics, background, leftPos + HIGH_X, topPos + HIGH_Y,
            176, 52 + menu.redHigh() * 18, BUTTON, BUTTON);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (isHovering(LOW_X, LOW_Y, BUTTON, BUTTON, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BatterySocketMenu.BUTTON_LOW);
                return true;
            }
            if (isHovering(HIGH_X, HIGH_Y, BUTTON, BUTTON, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BatterySocketMenu.BUTTON_HIGH);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BAR_X, BAR_BOTTOM - BAR_H, BAR_W, BAR_H, mouseX, mouseY)) {
            String delta = (menu.delta() >= 0 ? "+" : "") + menu.delta() + " FE/t";
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.charge()) + " / "
                    + UnitFormat.fe(menu.maxCharge())),
                Component.literal(delta));
        }
        if (isHovering(LOW_X, LOW_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.battery.no_signal", modeName(menu.redLow())));
        }
        if (isHovering(HIGH_X, HIGH_Y, BUTTON, BUTTON, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.battery.signal", modeName(menu.redHigh())));
        }
    }

    private static String modeName(int mode) {
        int id = mode < 0 || mode > 3 ? 3 : mode;
        return Component.translatable("gui.hbm1201machine.battery.mode." + id).getString();
    }
}
