package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.DfcCoreMenu;

/**
 * Old {@code gui_core.png}: fuel tanks at x=26/134, restriction-field and heat-saturation bars at
 * x=8/152, three machine slots at y=53.
 */
public class DfcCoreScreen extends BaseScreen<DfcCoreMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/dfc/gui_core.png");

    public DfcCoreScreen(DfcCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 26, topPos + 17, 16, 52,
            menu.firstFluid(), menu.firstAmount(), menu.firstCapacity());
        drawFluidGauge(graphics, leftPos + 134, topPos + 17, 16, 52,
            menu.secondFluid(), menu.secondAmount(), menu.secondCapacity());

        int fieldHeight = (int) Math.min(52.0D, Math.max(0.0D, menu.field() * 52.0D / 100.0D));
        if (fieldHeight > 0) {
            graphics.fill(leftPos + 8, topPos + 69 - fieldHeight, leftPos + 24,
                topPos + 69, 0xCC00AAFF);
        }
        int heatHeight = (int) Math.min(52.0D, Math.max(0.0D, menu.heat() * 52.0D / 100.0D));
        if (heatHeight > 0) {
            graphics.fill(leftPos + 152, topPos + 69 - heatHeight, leftPos + 168,
                topPos + 69, 0xCCFF5500);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, "F:" + menu.field(), 4, 60, 0x0088CC, false);
        graphics.drawString(font, "H:" + menu.heat(), 150, 60, 0xCC4400, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0x404040, false);
    }
}
