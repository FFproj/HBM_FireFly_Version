package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.DfcReceiverMenu;

/** Old {@code gui_receiver.png}: cryogel tank and the input/output readout. */
public class DfcReceiverScreen extends BaseScreen<DfcReceiverMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/dfc/gui_receiver.png");

    public DfcReceiverScreen(DfcReceiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 8, topPos + 17, 16, 52,
            menu.cryogelFluid(), menu.cryogelAmount(), menu.cryogelCapacity());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, "Input:", 40, 25, 0xFF7F7F, false);
        graphics.drawString(font, menu.joules() + " J", 50, 35, 0xFF7F7F, false);
        graphics.drawString(font, "Output:", 40, 45, 0xFF7F7F, false);
        graphics.drawString(font, UnitFormat.fe(menu.power()), 50, 55, 0xFF7F7F, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8, 72,
            0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(8, 17, 16, 52, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.mb(menu.cryogelAmount()) + " / "
                    + UnitFormat.mb(menu.cryogelCapacity()) + " Cryogel"));
        }
    }
}
