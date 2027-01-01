package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.DfcInjectorMenu;

/** Old {@code gui_injector.png}: two tanks and the identifier/container slots. */
public class DfcInjectorScreen extends BaseScreen<DfcInjectorMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/dfc/gui_injector.png");

    public DfcInjectorScreen(DfcInjectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 44, topPos + 17, 16, 52,
            menu.firstFluid(), menu.firstAmount(), menu.firstCapacity());
        drawFluidGauge(graphics, leftPos + 116, topPos + 17, 16, 52,
            menu.secondFluid(), menu.secondAmount(), menu.secondCapacity());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(44, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.mb(menu.firstAmount()) + " / "
                    + UnitFormat.mb(menu.firstCapacity())));
        }
        if (isHovering(116, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.mb(menu.secondAmount()) + " / "
                    + UnitFormat.mb(menu.secondCapacity())));
        }
    }
}
