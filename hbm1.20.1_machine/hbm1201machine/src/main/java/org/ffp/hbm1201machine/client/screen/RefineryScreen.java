package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.RefineryBehavior;
import org.ffp.hbm1201machine.common.menu.RefineryMenu;
import org.jetbrains.annotations.Nullable;

/** Oil refinery, old {@code gui_refinery.png} 182x240. */
public class RefineryScreen extends BaseScreen<RefineryMenu> {

    private static final int INPUT_X = 12;
    private static final int INPUT_Y = 17;
    private static final int INPUT_H = 70;
    private static final int OUTPUT_Y = 35;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int[] OUTPUT_X = {64, 82, 100, 118};
    private static final int ENERGY_X = 158;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_H = 88;

    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 182;
        this.imageHeight = 240;
        this.background = MachineGuiTextures.REFINERY;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + INPUT_Y, TANK_W, INPUT_H,
            menu.inputFluid(), menu.inputAmount(), RefineryBehavior.INPUT_CAPACITY);
        for (int i = 0; i < 4; i++) {
            drawFluidGauge(graphics, leftPos + OUTPUT_X[i], topPos + OUTPUT_Y, TANK_W, TANK_H,
                menu.outputFluid(i), menu.outputAmount(i), RefineryBehavior.OUTPUT_CAPACITY);
        }
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            TANK_W, ENERGY_H, 182, 0, 16, 88, menu.energy(), RefineryBehavior.MAX_POWER);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(INPUT_X, INPUT_Y, TANK_W, INPUT_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), RefineryBehavior.INPUT_CAPACITY, menu.inputPressure()));
        }
        for (int i = 0; i < 4; i++) {
            if (isHovering(OUTPUT_X[i], OUTPUT_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.outputFluid(i), menu.outputAmount(i),
                        RefineryBehavior.OUTPUT_CAPACITY, menu.outputPressure(i)));
            }
        }
        if (isHovering(ENERGY_X, ENERGY_Y, TANK_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(RefineryBehavior.MAX_POWER)));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity, int pressure) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        String line = name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity);
        if (pressure > 0) line += ", " + pressure + " PU";
        return Component.literal(line);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 73 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 11,
            imageHeight - 94, 0x404040, false);
    }
}
