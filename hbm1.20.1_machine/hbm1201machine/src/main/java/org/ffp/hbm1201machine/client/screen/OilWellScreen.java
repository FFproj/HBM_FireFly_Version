package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.OilWellMenu;
import org.ffp.hbm1201resource.common.fluid.ResourceFluids;

/**
 * Oil-well panel shared by well/pumpjack/fracking, matching the 1.7.10 jar's
 * {@code GUIMachineOilWell} (176x166): energy bar at (8,17), status icon at (35,17) from the
 * v=52 sprite strip, oil/gas gauges at (62,17)/(107,17), third tank at (40,37).
 */
public class OilWellScreen extends BaseScreen<OilWellMenu> {

    private static final int ENERGY_X = 8;
    private static final int ENERGY_TOP = 17;
    private static final int ENERGY_BOTTOM = 51;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 34;

    private static final int ICON_X = 35;
    private static final int ICON_Y = 17;
    private static final int ICON_SIZE = 16;

    private static final int OIL_X = 62;
    private static final int GAS_X = 107;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int FRACK_X = 40;
    private static final int FRACK_Y = 37;
    private static final int FRACK_W = 6;
    private static final int FRACK_H = 32;

    public OilWellScreen(OilWellMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.OIL_WELL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int max = (int) Math.max(1L, menu.energyCapacity());
        int fill = (int) Math.min(ENERGY_H, menu.energy() * ENERGY_H / max);
        if (fill > 0) {
            blit(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_BOTTOM - fill,
                176, ENERGY_H - fill, ENERGY_W, fill);
        }
        int indicator = menu.indicator();
        if (indicator != 0) {
            // Old GUI: sprite strip at (176 + (k-1)*16, 52); it covers the baked "running" check.
            blit(graphics, background, leftPos + ICON_X, topPos + ICON_Y,
                176 + (indicator - 1) * 16, 52, ICON_SIZE, ICON_SIZE);
        }
        if (menu.tankCount() < 3) {
            // Old GUI covers the third (fracksol) gauge strip for well/pumpjack.
            blit(graphics, background, leftPos + 34, topPos + 36, 192, 0, 18, 34);
        }
        drawFluidGauge(graphics, leftPos + OIL_X, topPos + TANK_Y, TANK_W, TANK_H,
            ResourceFluids.byId("oil"), menu.oilAmount(), menu.oilCapacity());
        drawFluidGauge(graphics, leftPos + GAS_X, topPos + TANK_Y, TANK_W, TANK_H,
            ResourceFluids.byId("gas"), menu.gasAmount(), menu.gasCapacity());
        if (menu.tankCount() >= 3) {
            drawFluidGauge(graphics, leftPos + FRACK_X, topPos + FRACK_Y, FRACK_W, FRACK_H,
                ResourceFluids.byId("fracksol"), menu.fracksolAmount(), menu.fracksolCapacity());
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_TOP, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.energy() + " / " + menu.energyCapacity() + " FE"));
        }
        if (isHovering(OIL_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine("gui.hbm1201machine.oil_well.oil",
                menu.oilAmount(), menu.oilCapacity()));
        }
        if (isHovering(GAS_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine("gui.hbm1201machine.oil_well.gas",
                menu.gasAmount(), menu.gasCapacity()));
        }
        if (menu.tankCount() >= 3
            && isHovering(FRACK_X, FRACK_Y, FRACK_W, FRACK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine("gui.hbm1201machine.oil_well.fracksol",
                menu.fracksolAmount(), menu.fracksolCapacity()));
        }
        if (isHovering(ICON_X, ICON_Y, ICON_SIZE, ICON_SIZE, mouseX, mouseY)
            && menu.indicator() != 0) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(
                menu.indicator() == 1 ? "gui.hbm1201machine.oil_well.max_depth"
                    : menu.indicator() == 3 ? "gui.hbm1201machine.oil_well.no_fracksol"
                    : "gui.hbm1201machine.oil_well.no_power_space"));
        }
    }


    private static Component tankLine(String labelKey, int amount, int capacity) {
        return Component.translatable("gui.hbm1201machine.tank_line",
            Component.translatable(labelKey), UnitFormat.mb(amount), UnitFormat.mb(capacity));
    }
}
