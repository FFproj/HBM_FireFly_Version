package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.FurnaceCombinationBehavior;
import org.ffp.hbm1201machine.common.menu.FurnaceCombinationMenu;
import org.jetbrains.annotations.Nullable;

/** Combination oven, old {@code gui_furnace_combination.png} panel (176x186). */
public class FurnaceCombinationScreen extends BaseScreen<FurnaceCombinationMenu> {

    private static final int TANK_X = 118;
    private static final int TANK_Y = 18;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int BAR_X = 45;
    private static final int BAR_W = 38;
    private static final int PROGRESS_Y = 37;
    private static final int HEAT_Y = 46;

    public FurnaceCombinationScreen(FurnaceCombinationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.background = MachineGuiTextures.FURNACE_COMBINATION;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawSheetGauge(graphics, background, leftPos + BAR_X, topPos + PROGRESS_Y, BAR_W, 5,
            176, 0, 38, 5, menu.progress(), FurnaceCombinationBehavior.PROCESS_TIME);
        drawSheetGauge(graphics, background, leftPos + BAR_X, topPos + HEAT_Y, BAR_W, 5,
            176, 5, 38, 5, menu.heat(), FurnaceCombinationBehavior.MAX_HEAT);
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), FurnaceCombinationBehavior.TANK_CAPACITY);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(BAR_X, PROGRESS_Y, BAR_W, 5, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.tu(menu.progress()) + " / " + UnitFormat.tu(FurnaceCombinationBehavior.PROCESS_TIME) + " TU"));
        }
        if (isHovering(BAR_X, HEAT_Y, BAR_W, 5, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                UnitFormat.tu(menu.heat()) + " / " + UnitFormat.tu(FurnaceCombinationBehavior.MAX_HEAT) + " TU"));
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.tankFluid(), menu.tankAmount(), FurnaceCombinationBehavior.TANK_CAPACITY));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        String name = new FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + ": " + UnitFormat.mb(amount) + " / " + UnitFormat.mb(capacity));
    }
}
