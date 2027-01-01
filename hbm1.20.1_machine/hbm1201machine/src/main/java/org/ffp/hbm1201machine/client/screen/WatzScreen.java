package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.ffp.hbm1201machine.common.menu.WatzMenu;

/** Old {@code gui_watz.png}: the pellet ring, three gauges, heat/flux and the on/off button. */
public class WatzScreen extends BaseScreen<WatzMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_watz.png");

    public WatzScreen(WatzMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 229;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + 142, topPos + 23, 6, 45,
            menu.coolantFluid(), menu.coolantAmount(), menu.coolantCapacity());
        drawFluidGauge(graphics, leftPos + 148, topPos + 23, 6, 45,
            menu.hotFluid(), menu.hotAmount(), menu.hotCapacity());
        drawFluidGauge(graphics, leftPos + 154, topPos + 23, 6, 45,
            menu.watzFluid(), menu.watzAmount(), menu.watzCapacity());
        graphics.fill(leftPos + 8, topPos + 8, leftPos + 26, topPos + 26,
            menu.running() ? 0xFF00AA00 : 0xFFAA0000);
        graphics.drawString(font, Component.translatable("gui.hbm1201machine.heat", menu.heat()),
            leftPos + 8, topPos + 30, 0xFFAA00, false);
        graphics.drawString(font, Component.literal(String.format(java.util.Locale.US,
            "Flux: %,.1f", menu.flux())), leftPos + 8, topPos + 40, 0x00FF00, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 93, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && minecraft.gameMode != null
            && inside(mouseX, mouseY, leftPos + 8, topPos + 8, 18, 18)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WatzMenu.BUTTON_TOGGLE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + 8, topPos + 8, 18, 18)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.running() ? "gui.hbm1201machine.watz.running"
                    : "gui.hbm1201machine.watz.stopped"));
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width,
                                  int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
