package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.RadiolysisBehavior;
import org.ffp.hbm1201machine.common.menu.RadiolysisMenu;
import org.jetbrains.annotations.Nullable;

/**
 * Radiolysis chamber, old {@code gui_radiolysis.png} (230x166): energy bar (8,17..51) 16x34,
 * input tank x=61 bottom=69 8x52, two output tanks x=87 bottom=33/69 12x16. The old GUI
 * constants are bottom edges; {@code drawFluidGauge} takes the top edge, so subtract the height.
 */
public class RadiolysisScreen extends BaseScreen<RadiolysisMenu> {

    private static final int ENERGY_X = 8;
    private static final int ENERGY_Y = 17;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 34;

    private static final int INPUT_X = 61;
    private static final int INPUT_BOTTOM = 69;
    private static final int INPUT_W = 8;
    private static final int INPUT_H = 52;
    private static final int INPUT_Y = INPUT_BOTTOM - INPUT_H;

    private static final int OUT1_X = 87;
    private static final int OUT1_BOTTOM = 33;
    private static final int OUT2_BOTTOM = 69;
    private static final int OUT_W = 12;
    private static final int OUT_H = 16;
    private static final int OUT1_Y = OUT1_BOTTOM - OUT_H;
    private static final int OUT2_Y = OUT2_BOTTOM - OUT_H;

    public RadiolysisScreen(RadiolysisMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 166;
        this.background = MachineGuiTextures.RADIOLYSIS;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 240, 0, 16, 34, menu.power(), RadiolysisBehavior.MAX_POWER);
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + INPUT_Y, INPUT_W, INPUT_H,
            menu.inputFluid(), menu.inputAmount(), RadiolysisBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUT1_X, topPos + OUT1_Y, OUT_W, OUT_H,
            menu.out1Fluid(), menu.out1Amount(), RadiolysisBehavior.TANK_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUT1_X, topPos + OUT2_Y, OUT_W, OUT_H,
            menu.out2Fluid(), menu.out2Amount(), RadiolysisBehavior.TANK_CAPACITY);
        Component state = Component.translatable(menu.isRunning()
            ? "gui.hbm1201machine.radiolysis.cracking"
            : (menu.heat() > 100 ? "gui.hbm1201machine.radiolysis.ready"
                : "gui.hbm1201machine.radiolysis.cold"));
        graphics.drawString(font,
            Component.translatable("gui.hbm1201machine.radiolysis.heat_state", menu.heat(), state),
            leftPos + 30, topPos + 90, menu.heat() > 100 ? 0x308030 : 0x606060, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.energy", menu.power(), RadiolysisBehavior.MAX_POWER + " FE"));
        }
        if (isHovering(INPUT_X, INPUT_Y, INPUT_W, INPUT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.inputFluid(), menu.inputAmount()));
        }
        if (isHovering(OUT1_X, OUT1_Y, OUT_W, OUT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.out1Fluid(), menu.out1Amount()));
        }
        if (isHovering(OUT1_X, OUT2_Y, OUT_W, OUT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.out2Fluid(), menu.out2Amount()));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + ": " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(RadiolysisBehavior.TANK_CAPACITY));
    }
}
