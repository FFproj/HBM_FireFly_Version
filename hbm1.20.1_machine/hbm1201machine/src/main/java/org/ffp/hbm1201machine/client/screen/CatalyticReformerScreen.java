package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.CatalyticReformerBehavior;
import org.ffp.hbm1201machine.common.menu.CatalyticReformerMenu;
import org.jetbrains.annotations.Nullable;

/** Catalytic reformer, old {@code gui_catalytic_reformer.png} 176x238. */
public class CatalyticReformerScreen extends BaseScreen<CatalyticReformerMenu> {

    private static final int INPUT_X = 35;
    private static final int INPUT_Y = 18;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int[] OUTPUT_X = {107, 125, 143};
    private static final int ENERGY_X = 17;
    private static final int ENERGY_Y = 18;
    private static final int ENERGY_H = 52;

    public CatalyticReformerScreen(CatalyticReformerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 238;
        this.background = MachineGuiTextures.CATALYTIC_REFORMER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + INPUT_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), CatalyticReformerBehavior.INPUT_CAPACITY);
        for (int i = 0; i < 3; i++) {
            drawFluidGauge(graphics, leftPos + OUTPUT_X[i], topPos + TANK_Y, TANK_W, TANK_H,
                menu.outputFluid(i), menu.outputAmount(i), CatalyticReformerBehavior.OUTPUT_CAPACITY);
        }
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            TANK_W, ENERGY_H, 176, 0, 16, 52, menu.energy(), CatalyticReformerBehavior.MAX_POWER);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(INPUT_X, INPUT_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(),
                    CatalyticReformerBehavior.INPUT_CAPACITY, menu.inputPressure()));
        }
        for (int i = 0; i < 3; i++) {
            if (isHovering(OUTPUT_X[i], TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                tooltip(graphics, mouseX, mouseY,
                    tankLine(menu.outputFluid(i), menu.outputAmount(i),
                        CatalyticReformerBehavior.OUTPUT_CAPACITY, menu.outputPressure(i)));
            }
        }
        if (isHovering(ENERGY_X, ENERGY_Y, TANK_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.fe(menu.energy()) + " / " + UnitFormat.fe(CatalyticReformerBehavior.MAX_POWER)));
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
