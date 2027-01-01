package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.LargeTurbineBehavior;
import org.ffp.hbm1201machine.common.menu.LargeTurbineMenu;
import org.jetbrains.annotations.Nullable;

/** Large turbine, old {@code generators/gui_turbine_large.png} 176x168. */
public class LargeTurbineScreen extends BaseScreen<LargeTurbineMenu> {

    private static final int IN_X = 62;
    private static final int OUT_X = 134;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 123;
    private static final int ENERGY_Y = 35;
    private static final int ENERGY_W = 7;
    private static final int ENERGY_H = 34;

    public LargeTurbineScreen(LargeTurbineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 168;
        this.background = MachineGuiTextures.LARGE_TURBINE;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + IN_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), LargeTurbineBehavior.INPUT_CAPACITY);
        drawFluidGauge(graphics, leftPos + OUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), LargeTurbineBehavior.OUTPUT_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 7, 34, menu.energy(), LargeTurbineBehavior.MAX_POWER);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(IN_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.inputFluid(), menu.inputAmount(),
                LargeTurbineBehavior.INPUT_CAPACITY));
        }
        if (isHovering(OUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.outputFluid(), menu.outputAmount(),
                LargeTurbineBehavior.OUTPUT_CAPACITY));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(LargeTurbineBehavior.MAX_POWER) + " FE"));
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        String name = fluid == null ? "Empty"
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " / " + capacity + " mB");
    }
}
