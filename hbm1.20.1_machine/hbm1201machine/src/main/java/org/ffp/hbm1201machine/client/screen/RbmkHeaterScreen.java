package org.ffp.hbm1201machine.client.screen;

import com.fireflytech.core.client.screen.BaseScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.ffp.hbm1201machine.common.menu.RbmkHeaterMenu;

/** Old {@code gui_rbmk_heater.png}: input/output tanks and column heat. */
public class RbmkHeaterScreen extends BaseScreen<RbmkHeaterMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/reactors/gui_rbmk_heater.png");
    private static final int FEED_X = 68;
    private static final int PRODUCT_X = 126;
    private static final int TANK_Y = 24;
    private static final int TANK_W = 16;
    private static final int TANK_H = 58;

    public RbmkHeaterScreen(RbmkHeaterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + FEED_X, topPos + TANK_Y, TANK_W - 2, TANK_H,
            menu.feedFluid(), menu.feedAmount(), menu.feedCapacity());
        drawFluidGauge(graphics, leftPos + PRODUCT_X, topPos + TANK_Y, TANK_W - 2, TANK_H,
            menu.productFluid(), menu.productAmount(), menu.productCapacity());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, leftPos + FEED_X, topPos + TANK_Y, TANK_W, TANK_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                fluidName(menu.feedFluid()) + ": " + menu.feedAmount() + " / "
                    + menu.feedCapacity() + " mB   Heat: " + menu.heat() + "°C"));
            return;
        }
        if (inside(mouseX, mouseY, leftPos + PRODUCT_X, topPos + TANK_Y, TANK_W, TANK_H)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                fluidName(menu.productFluid()) + ": " + menu.productAmount() + " / "
                    + menu.productCapacity() + " mB"));
        }
    }

    private static String fluidName(Fluid fluid) {
        if (fluid == null) return "Empty";
        return new FluidStack(fluid, 1).getDisplayName().getString();
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
