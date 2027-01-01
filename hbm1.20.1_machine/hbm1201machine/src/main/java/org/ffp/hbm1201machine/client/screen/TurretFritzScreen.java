package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import org.ffp.hbm1201machine.common.menu.TurretFritzMenu;

/** Fritz panel: the shared turret sheet plus the diesel gauge at (134,63,7x52). */
public class TurretFritzScreen extends AbstractTurretScreen<TurretFritzMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/gui/weapon/gui_turret_fritz.png");
    private static final int TANK_X = 134;
    private static final int TANK_Y = 63;
    private static final int TANK_W = 7;
    private static final int TANK_H = 52;

    public TurretFritzScreen(TurretFritzMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderPanel(graphics, partialTick, mouseX, mouseY);
        FluidStack fluid = this.menu.fluidStack();
        if (fluid.isEmpty()) return;
        drawFluidGauge(graphics, this.leftPos + TANK_X, this.topPos + TANK_Y,
            TANK_W, TANK_H, fluid.getFluid(), this.menu.fluidAmount(),
            this.menu.fluidCapacity());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltips(graphics, mouseX, mouseY);
        int x = this.leftPos + TANK_X;
        int y = this.topPos + TANK_Y;
        if (mouseX >= x && mouseX < x + TANK_W && mouseY >= y && mouseY < y + TANK_H) {
            FluidStack fluid = this.menu.fluidStack();
            Component name = fluid.isEmpty()
                ? Component.translatable("tooltip.hbm1201machine.turret_fritz.empty")
                : fluid.getDisplayName();
            tooltip(graphics, mouseX, mouseY, name, Component.literal(
                this.menu.fluidAmount() + " / " + this.menu.fluidCapacity() + " mB"));
        }
    }
}
