package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.CokerBehavior;
import org.ffp.hbm1201machine.common.menu.CokerMenu;
import org.jetbrains.annotations.Nullable;

/** Coker, old {@code gui_coker.png} 176x204. */
public class CokerScreen extends BaseScreen<CokerMenu> {

    private static final int INPUT_X = 35;
    private static final int BYPRODUCT_X = 125;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int PROGRESS_X = 61;
    private static final int PROGRESS_Y = 46;
    private static final int BAR_W = 53;
    private static final int BAR_H = 5;
    private static final int HEAT_Y = 55;

    public CokerScreen(CokerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.COKER;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + INPUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), CokerBehavior.INPUT_CAPACITY);
        drawFluidGauge(graphics, leftPos + BYPRODUCT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.byproductFluid(), menu.byproductAmount(), CokerBehavior.BYPRODUCT_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + PROGRESS_X, topPos + PROGRESS_Y,
            BAR_W, BAR_H, 176, 0, 53, 5, menu.progress(), CokerBehavior.PROCESS_TIME);
        drawSheetGauge(graphics, background, leftPos + PROGRESS_X, topPos + HEAT_Y,
            BAR_W, BAR_H, 176, 5, 53, 5, menu.heat(), CokerBehavior.MAX_HEAT);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(INPUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), CokerBehavior.INPUT_CAPACITY));
        }
        if (isHovering(BYPRODUCT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.byproductFluid(), menu.byproductAmount(), CokerBehavior.BYPRODUCT_CAPACITY));
        }
        if (isHovering(PROGRESS_X, PROGRESS_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.tu(menu.progress()) + " / " + UnitFormat.tu(CokerBehavior.PROCESS_TIME) + " TU"));
        }
        if (isHovering(PROGRESS_X, HEAT_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.tu(menu.heat()) + " / " + UnitFormat.tu(CokerBehavior.MAX_HEAT) + " TU"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }
}
