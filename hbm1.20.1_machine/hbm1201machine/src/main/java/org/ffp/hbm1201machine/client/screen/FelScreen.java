package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import org.ffp.hbm1201machine.common.item.FelCrystalItem;
import org.ffp.hbm1201machine.common.menu.FelMenu;

/**
 * FEL, old {@code gui_fel.png} (203x169): energy gauge (182,27) 16x113, fire button (142,41)
 * 29x17, beam line at y=31 from x=113..135, LIVE / ERR status in the title row.
 */
public class FelScreen extends BaseScreen<FelMenu> {

    public FelScreen(FelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 203;
        this.imageHeight = 169;
        this.background = MachineGuiTextures.FEL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + 182, topPos + 27, 16, 113,
            203, 17, 16, 113, menu.energy(), menu.maxEnergy());
        if (menu.isOn()) {
            graphics.blit(background, leftPos + 142, topPos + 41, 29, 17,
                203, 0, 29, 17, 256, 256);
        }

        if (menu.isOn()) {
            String status = menu.powerStarved() ? "PWR"
                : menu.misalignedSilex() ? "ROT"
                : (menu.missingSilex() ? "ERR" : "LIVE");
            int color = menu.powerStarved() || menu.misalignedSilex() ? 0xFFAA00
                : (menu.missingSilex() ? 0xFF4040 : 0x40FF40);
            int width = font.width(status);
            graphics.drawString(font, status, leftPos + imageWidth / 2 - width / 2,
                topPos + 7, color, false);
        }

        FelCrystalItem.Wavelength mode =
            FelCrystalItem.Wavelength.byOrdinal(menu.modeOrdinal());
        if (menu.isOn() && mode != FelCrystalItem.Wavelength.NULL && menu.energy() > 0) {
            int color = mode == FelCrystalItem.Wavelength.VISIBLE ? rainbow() : mode.guiColor();
            graphics.fill(leftPos + 113, topPos + 31, leftPos + 135, topPos + 33,
                0xFF000000 | color);
        }
    }

    private static int rainbow() {
        float hue = (System.currentTimeMillis() % 4000L) / 4000.0F;
        return java.awt.Color.HSBtoRGB(hue, 0.5F, 1.0F) & 0xFFFFFF;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = (int) mouseX - leftPos;
            int y = (int) mouseY - topPos;
            if (x >= 142 && x < 142 + 29 && y > 41 && y <= 41 + 17) {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(182, 27, 16, 113, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.energy(), menu.maxEnergy() + " FE"));
        }
        if (isHovering(142, 41, 29, 17, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isOn() ? "gui.hbm1201machine.fel.click_off"
                    : "gui.hbm1201machine.fel.click_on"));
        }
        if (menu.isOn() && isHovering(113, 29, 22, 6, mouseX, mouseY)) {
            FelCrystalItem.Wavelength mode =
                FelCrystalItem.Wavelength.byOrdinal(menu.modeOrdinal());
            tooltip(graphics, mouseX, mouseY,
                status(mode, menu));
        }
    }

    private static Component status(FelCrystalItem.Wavelength mode, FelMenu menu) {
        if (mode == FelCrystalItem.Wavelength.NULL) {
            return Component.translatable("gui.hbm1201machine.fel.no_crystal");
        }
        if (menu.powerStarved()) {
            return Component.translatable("gui.hbm1201machine.fel.power_starved",
                menu.requiredPower());
        }
        if (menu.misalignedSilex()) {
            return Component.translatable("gui.hbm1201machine.fel.misaligned");
        }
        if (menu.missingSilex()) {
            return Component.translatable("gui.hbm1201machine.fel.missing_silex");
        }
        return Component.translatable("gui.hbm1201machine.fel.silex_at", menu.distance());
    }
}
