package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.IcfPressMenu;

/** Old {@code gui_icf_press.png}: empty pellet, DT pellet, deuterium/tritium tanks. */
public class IcfPressScreen extends BaseScreen<IcfPressMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/processing/gui_icf_press.png");

    public IcfPressScreen(IcfPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 179;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 44, topPos + 18, 16, 52,
            menu.deuteriumFluid(), menu.deuteriumAmount(), menu.deuteriumCapacity());
        drawFluidGauge(graphics, leftPos + 152, topPos + 18, 16, 52,
            menu.tritiumFluid(), menu.tritiumAmount(), menu.tritiumCapacity());
        int muon = (int) Math.min(52.0D, menu.muon() * 52.0D / 16.0D);
        if (muon > 0) {
            graphics.fill(leftPos + 28, topPos + 70 - muon, leftPos + 32, topPos + 70,
                0xCC66FF66);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
