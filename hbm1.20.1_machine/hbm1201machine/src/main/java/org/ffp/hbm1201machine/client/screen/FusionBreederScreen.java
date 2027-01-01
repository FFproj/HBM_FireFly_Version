package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.FusionBreederMenu;

/** Old {@code gui_fusion_breeder.png}: two tanks, three slots and the neutron-flux progress bar. */
public class FusionBreederScreen extends BaseScreen<FusionBreederMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_fusion_breeder.png");

    public FusionBreederScreen(FusionBreederMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 200;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 26, topPos + 18, 16, 52,
            menu.inputFluid(), menu.inputAmount(), menu.inputCapacity());
        drawFluidGauge(graphics, leftPos + 134, topPos + 18, 16, 52,
            menu.outputFluid(), menu.outputAmount(), menu.outputCapacity());
        int width = Math.min(36, menu.progress() * 36 / 100);
        if (width > 0) {
            blit(graphics, TEXTURE, leftPos + 67, topPos + 48, 176, 0, width, 10);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 35,
            imageHeight - 93, 0x404040, false);
    }
}
