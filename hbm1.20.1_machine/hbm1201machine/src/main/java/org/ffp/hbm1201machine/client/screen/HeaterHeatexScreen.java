package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.HeaterHeatexMenu;
import org.jetbrains.annotations.Nullable;

/** Heat exchanger, old {@code gui_heatex.png} 176x204 layout. */
public class HeaterHeatexScreen extends BaseScreen<HeaterHeatexMenu> {

    private static final int IN_X = 44;
    private static final int OUT_X = 116;
    private static final int TANK_Y = 36;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;
    private static final int FIELD_X = 73;
    private static final int AMOUNT_Y = 31;
    private static final int DELAY_Y = 49;
    private static final int FIELD_W = 30;
    private static final int FIELD_H = 10;
    private static final int FIELD_COLOR = 0x00FF00;

    public HeaterHeatexScreen(HeaterHeatexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.background = MachineGuiTextures.HEATEX;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + IN_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.inputFluid(), menu.inputAmount(), menu.capacity());
        drawFluidGauge(graphics, leftPos + OUT_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.outputFluid(), menu.outputAmount(), menu.capacity());

        graphics.drawString(font, Integer.toString(menu.amountToCool()),
            leftPos + FIELD_X, topPos + AMOUNT_Y, FIELD_COLOR, false);
        graphics.drawString(font, Integer.toString(menu.tickDelay()),
            leftPos + FIELD_X, topPos + DELAY_Y, FIELD_COLOR, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(FIELD_X, AMOUNT_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
                sendButton(HeaterHeatexMenu.BUTTON_AMOUNT);
                return true;
            }
            if (isHovering(FIELD_X, DELAY_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
                sendButton(HeaterHeatexMenu.BUTTON_DELAY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendButton(int id) {
        playButtonClick();
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(IN_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.inputFluid(), menu.inputAmount(), menu.inputPressure()));
        }
        if (isHovering(OUT_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                tankLine(menu.outputFluid(), menu.outputAmount(), menu.outputPressure()));
        }
        if (isHovering(FIELD_X, AMOUNT_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.heater_heatex.amount_per_cycle"),
                Component.translatable("gui.hbm1201machine.heater_heatex.cycle_amounts"));
        }
        if (isHovering(FIELD_X, DELAY_Y, FIELD_W, FIELD_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable("gui.hbm1201machine.heater_heatex.cycle_delay"),
                Component.translatable("gui.hbm1201machine.heater_heatex.cycle_delays"));
        }
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int pressure) {
        if (fluid == null || amount <= 0) return Component.translatable("gui.hbm1201machine.empty");
        if (pressure > 0) {
            return Component.literal(new FluidStack(fluid, amount).getDisplayName().getString()
                + " " + UnitFormat.mb(amount) + ", " + pressure + " PU");
        }
        return Component.literal(new FluidStack(fluid, amount).getDisplayName().getString()
            + " " + UnitFormat.mb(amount));
    }
}
