package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.IcfMenu;

/** Old {@code gui_icf.png}: sodium, hot sodium and stellar flux tanks plus laser/heat status. */
public class IcfScreen extends BaseScreen<IcfMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_icf.png");

    public IcfScreen(IcfMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 222;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 44, topPos + 18, 16, 70,
            menu.sodiumFluid(), menu.sodiumAmount(), menu.sodiumCapacity());
        drawFluidGauge(graphics, leftPos + 188, topPos + 18, 16, 70,
            menu.hotFluid(), menu.hotAmount(), menu.hotCapacity());
        drawFluidGauge(graphics, leftPos + 224, topPos + 18, 16, 70,
            menu.fluxFluid(), menu.fluxAmount(), menu.fluxCapacity());
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.icf.laser", menu.laser()),
            leftPos + 80, topPos + 110, 0x00AAFF, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.heat", menu.heat()),
            leftPos + 80, topPos + 120, 0xFFAA00, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 44,
            imageHeight - 93, 0x404040, false);
    }
}
