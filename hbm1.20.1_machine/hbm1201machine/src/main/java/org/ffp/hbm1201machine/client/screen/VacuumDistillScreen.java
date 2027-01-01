package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.VacuumDistillBehavior;
import org.ffp.hbm1201machine.common.menu.VacuumDistillMenu;
import org.jetbrains.annotations.Nullable;

/** Vacuum distillation tower, old {@code gui_vacuum_distill.png} 176x238. */
public class VacuumDistillScreen extends BaseScreen<VacuumDistillMenu> {

    private static final int TOP = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int ENERGY_X = 26;
    private static final int INPUT_X = 44;
    private static final int[] OUTPUT_X = {80, 98, 116, 134};

    public VacuumDistillScreen(VacuumDistillMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 238;
        this.background = MachineGuiTextures.VACUUM_DISTILL;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + TOP, TANK_W, TANK_H,
            176, 0, 16, 52, menu.energy(), VacuumDistillBehavior.MAX_POWER);
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + TOP, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), VacuumDistillBehavior.INPUT_CAPACITY);
        for (int i = 0; i < 4; i++) {
            drawFluidGauge(graphics, leftPos + OUTPUT_X[i], topPos + TOP, TANK_W, TANK_H,
                menu.outputFluid(i), menu.outputAmount(i), VacuumDistillBehavior.OUTPUT_CAPACITY);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X, TOP, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(VacuumDistillBehavior.MAX_POWER)));
        }
        if (isHovering(INPUT_X, TOP, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(),
                    VacuumDistillBehavior.INPUT_CAPACITY, menu.inputPressure()));
        }
        for (int i = 0; i < 4; i++) {
            if (isHovering(OUTPUT_X[i], TOP, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.outputFluid(i), menu.outputAmount(i),
                        VacuumDistillBehavior.OUTPUT_CAPACITY, menu.outputPressure(i)));
            }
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
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 5, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }
}
