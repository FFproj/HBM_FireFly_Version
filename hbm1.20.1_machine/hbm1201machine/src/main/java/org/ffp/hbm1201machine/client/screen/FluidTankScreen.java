package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.FluidTankMenu;

/**
 * Fluid tank, mapped from the old {@code GUIBarrel} (the actual tank GUI in the 1.7.10 revision —
 * {@code GUIMachineFluidTank} is an orphan there). Same 176x166 sheet, tank cut-out at (71,17)
 * 34x52 and the six old upgrade frames left as UI shell (no interactive slots yet).
 */
public class FluidTankScreen extends BaseScreen<FluidTankMenu> {

    private static final int TANK_X = 71;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 34;
    private static final int TANK_H = 52;
    private static final int INFO_X = 8;
    private static final int INFO_Y = 6;
    private static final int PRESSURE_X = 152;
    private static final int PRESSURE_Y = 35;
    private static final int PRESSURE_SIZE = 16;

    public FluidTankScreen(FluidTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.BARREL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fluid(), menu.amount(), menu.capacity());
        drawInfoIcon(graphics, INFO_BLUE_SMALL, leftPos + INFO_X, topPos + INFO_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component tier = Component.translatable("gui.hbm1201machine.tank.tier", menu.tier());
        graphics.drawString(font, tier, imageWidth - 8 - font.width(tier), 6, 0x404040, false);
        // Empty tanks show no default 0 PU/air label; pressure appears once it is actually set.
        if (menu.pressure() > 0) {
            Component pressure = Component.literal(menu.pressure() + " PU");
            graphics.drawString(font, pressure, imageWidth - 8 - font.width(pressure), 55,
                0xCC2222, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(PRESSURE_X, PRESSURE_Y, PRESSURE_SIZE, PRESSURE_SIZE, mouseX, mouseY)) {
            playButtonClick();
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FluidTankMenu.BUTTON_PRESSURE);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            if (menu.fluid() == null) {
                tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.empty"));
            } else {
                tooltip(graphics, mouseX, mouseY,
                    Component.translatable("gui.hbm1201machine.fluid",
                        new FluidStack(menu.fluid(), 1).getDisplayName(),
                        UnitFormat.mb(menu.amount()), UnitFormat.mb(menu.capacity())),
                    Component.translatable("gui.hbm1201machine.tank.tier", menu.tier()),
                    menu.pressure() > 0
                        ? Component.translatable("gui.hbm1201machine.fluid_tank.pressure_line",
                            menu.pressure())
                        : Component.translatable("gui.hbm1201machine.fluid_tank.atmospheric"));
            }
        }
        if (isHovering(INFO_X, INFO_Y, 8, 8, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.tank.tier", menu.tier()),
                Component.translatable("gui.hbm1201machine.tank.capacity", UnitFormat.mb(menu.capacity())));
        }
        if (isHovering(PRESSURE_X, PRESSURE_Y, PRESSURE_SIZE, PRESSURE_SIZE, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.fluid_tank.pressure", menu.pressure()),
                Component.translatable("gui.hbm1201machine.fluid_tank.cycle_hint"));
        }
    }
}
