package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.FusionTorusMenu;

/** Old {@code gui_fusion_torus.png}: three fuel tanks, plasma output and the ignition lamps. */
public class FusionTorusScreen extends BaseScreen<FusionTorusMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_fusion_torus.png");

    public FusionTorusScreen(FusionTorusMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 244;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 44, topPos + 18, 16, 52,
            menu.fluid(0), menu.amount(0), menu.capacity(0));
        drawFluidGauge(graphics, leftPos + 62, topPos + 18, 16, 52,
            menu.fluid(1), menu.amount(1), menu.capacity(1));
        drawFluidGauge(graphics, leftPos + 80, topPos + 18, 16, 52,
            menu.fluid(2), menu.amount(2), menu.capacity(2));
        drawFluidGauge(graphics, leftPos + 152, topPos + 18, 16, 52,
            menu.fluid(3), menu.amount(3), menu.capacity(3));
        drawFluidGauge(graphics, leftPos + 188, topPos + 46, 16, 52,
            menu.coldFluid(), menu.coldAmount(), menu.coldCapacity());
        drawFluidGauge(graphics, leftPos + 206, topPos + 46, 16, 52,
            menu.hotFluid(), menu.hotAmount(), menu.hotCapacity());

        if (menu.ignited()) {
            blit(graphics, TEXTURE, leftPos + 180, topPos + 115, 246, 14, 8, 8);
        }
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.fusion_torus.plasma", menu.plasma()),
            leftPos + 98, topPos + 84, 0xFF00AA, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.fusion_torus.klystron", menu.klystron()),
            leftPos + 98, topPos + 94, 0x00AAFF, false);
        graphics.drawString(font, Component.literal(String.format(java.util.Locale.US,
            "Flux: %,.1f", menu.flux())), leftPos + 98, topPos + 104, 0x00FF00, false);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.fusion_torus.temp", menu.temperature()),
            leftPos + 98, topPos + 114, 0x00FFFF, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 106 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 35,
            imageHeight - 93, 0x404040, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < 4; i++) {
            int x = leftPos + (i == 3 ? 152 : 44 + i * 18);
            if (inside(mouseX, mouseY, x, topPos + 18, 16, 52)) {
                tooltip(graphics, mouseX, mouseY, Component.literal(
                    menu.amount(i) + " / " + menu.capacity(i) + " mB"));
                return;
            }
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width,
                                  int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
