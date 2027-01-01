package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.BatteryMenu;

/** Old {@code MachineBattery} panel (176x166): energy bar, redstone low/high, priority. */
public class BatteryScreen extends BaseScreen<BatteryMenu> {

    private static final int BAR_X = 62;
    private static final int BAR_BOTTOM = 69;
    private static final int BAR_H = 52;

    public BatteryScreen(BatteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.BATTERY;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long max = Math.max(1, menu.capacity());
        int energy = (int) Math.min(BAR_H, menu.energy() * BAR_H / max);
        if (energy > 0) {
            blit(graphics, background, leftPos + BAR_X, topPos + BAR_BOTTOM - energy,
                176, BAR_H - energy, 52, energy);
        }
        blit(graphics, background, leftPos + 133, topPos + 16,
            176, 52 + menu.redLow() * 18, 18, 18);
        blit(graphics, background, leftPos + 133, topPos + 52,
            176, 52 + menu.redHigh() * 18, 18, 18);
        blit(graphics, background, leftPos + 152, topPos + 35,
            194, 52 + menu.priority() * 16 - 16, 16, 16);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (isHovering(133, 16, 18, 18, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BatteryMenu.BUTTON_RED_LOW);
                return true;
            }
            if (isHovering(133, 52, 18, 18, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BatteryMenu.BUTTON_RED_HIGH);
                return true;
            }
            if (isHovering(152, 35, 16, 16, mouseX, mouseY)) {
                playButtonClick();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    BatteryMenu.BUTTON_PRIORITY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BAR_X, BAR_BOTTOM - BAR_H, 52, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(menu.capacity())));
        }
        if (isHovering(133, 16, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.battery.no_signal", modeName(menu.redLow())));
        }
        if (isHovering(133, 52, 18, 18, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.battery.signal", modeName(menu.redHigh())));
        }
        if (isHovering(152, 35, 16, 16, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.battery.priority", priorityName(menu.priority())));
        }
    }

    private static String modeName(int mode) {
        int id = mode < 0 || mode > 3 ? 3 : mode;
        return Component.translatable("gui.hbm1201machine.battery.mode." + id).getString();
    }

    private static String priorityName(int ordinal) {
        int id = Math.max(0, Math.min(4, ordinal));
        return Component.translatable("gui.hbm1201machine.battery.priority." + id).getString();
    }
}
