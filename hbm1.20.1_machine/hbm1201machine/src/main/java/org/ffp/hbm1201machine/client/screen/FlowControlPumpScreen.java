package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.menu.FlowControlPumpMenu;

/**
 * Active fluid pump GUI (分析/210). Two fluid gauges, throughput and pressure buttons, plus the
 * redstone/working state. Drawn on a flat panel (no old sheet exists for the active variant).
 */
public class FlowControlPumpScreen extends BaseScreen<FlowControlPumpMenu> {

    private static final int GAUGE_Y = 22;
    private static final int GAUGE_W = 22;
    private static final int GAUGE_H = 44;
    private static final int IN_GAUGE_X = 12;
    private static final int OUT_GAUGE_X = 182;
    private static final int BUTTON_X = 40;
    private static final int BUTTON_W = 136;
    private static final int BUTTON_H = 14;
    private static final int THROUGHPUT_Y = 22;
    private static final int IN_PRESSURE_Y = 40;
    private static final int OUT_PRESSURE_Y = 58;
    private static final int STATUS_Y = 78;

    public FlowControlPumpScreen(FlowControlPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 216;
        this.imageHeight = 166;
        this.background = null;
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + IN_GAUGE_X, topPos + GAUGE_Y, GAUGE_W, GAUGE_H,
            menu.inputFluid(), menu.inputAmount(), menu.capacity());
        drawFluidGauge(graphics, leftPos + OUT_GAUGE_X, topPos + GAUGE_Y, GAUGE_W, GAUGE_H,
            menu.outputFluid(), menu.outputAmount(), menu.capacity());

        button(graphics, BUTTON_X, THROUGHPUT_Y, Component.translatable(
            "gui.hbm1201machine.flow_control_pump.throughput", menu.throughput()), 0xFF2F4F6F);
        button(graphics, BUTTON_X, IN_PRESSURE_Y, Component.translatable(
            "gui.hbm1201machine.flow_control_pump.input_pressure_label", menu.inputPressure()),
            menu.powered() ? 0xFF5A2020 : 0xFF373737);
        button(graphics, BUTTON_X, OUT_PRESSURE_Y, Component.translatable(
            "gui.hbm1201machine.flow_control_pump.output_pressure_label", menu.outputPressure()),
            menu.powered() ? 0xFF5A2020 : 0xFF373737);

        Component status = Component.translatable(menu.powered()
                ? "gui.hbm1201machine.flow_control_pump.redstone_on"
                : "gui.hbm1201machine.flow_control_pump.redstone_off")
            .append(Component.translatable(menu.working()
                ? "gui.hbm1201machine.flow_control_pump.working"
                : "gui.hbm1201machine.flow_control_pump.idle"));
        graphics.drawString(font, status, leftPos + BUTTON_X, topPos + STATUS_Y, 0xA0A0A0, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, "IN", IN_GAUGE_X + (GAUGE_W - font.width("IN")) / 2,
            GAUGE_Y + GAUGE_H + 3, 0xE0E0E0, false);
        graphics.drawString(font, "OUT", OUT_GAUGE_X + (GAUGE_W - font.width("OUT")) / 2,
            GAUGE_Y + GAUGE_H + 3, 0xE0E0E0, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (clickButton(BUTTON_X, THROUGHPUT_Y, mouseX, mouseY)) {
                send(FlowControlPumpMenu.BUTTON_THROUGHPUT);
                return true;
            }
            if (clickButton(BUTTON_X, IN_PRESSURE_Y, mouseX, mouseY)) {
                send(FlowControlPumpMenu.BUTTON_INPUT_PRESSURE);
                return true;
            }
            if (clickButton(BUTTON_X, OUT_PRESSURE_Y, mouseX, mouseY)) {
                send(FlowControlPumpMenu.BUTTON_OUTPUT_PRESSURE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(IN_GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, fluidLine("Input", menu.inputFluid(),
                menu.inputAmount()));
        }
        if (isHovering(OUT_GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, fluidLine("Output", menu.outputFluid(),
                menu.outputAmount()));
        }
        if (isHovering(BUTTON_X, THROUGHPUT_Y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.flow_control_pump.rate_hint"));
        }
        if (isHovering(BUTTON_X, IN_PRESSURE_Y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.flow_control_pump.input_pressure"));
        }
        if (isHovering(BUTTON_X, OUT_PRESSURE_Y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable("gui.hbm1201machine.flow_control_pump.output_pressure"));
        }
    }

    private Component fluidLine(String side, net.minecraft.world.level.material.Fluid fluid,
                                int amount) {
        if (fluid == null) return Component.translatable(
            "gui.hbm1201machine.flow_control_pump.side_empty", side);
        return Component.translatable("gui.hbm1201machine.fluid",
            new FluidStack(fluid, 1).getDisplayName(), UnitFormat.mb(amount),
            UnitFormat.mb(menu.capacity()));
    }

    private void send(int id) {
        playButtonClick();
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private boolean clickButton(int x, int y, double mouseX, double mouseY) {
        return isHovering(x, y, BUTTON_W, BUTTON_H, mouseX, mouseY);
    }

    private void button(GuiGraphics graphics, int x, int y, Component text, int colour) {
        int px = leftPos + x;
        int py = topPos + y;
        graphics.fill(px, py, px + BUTTON_W, py + BUTTON_H, colour);
        graphics.renderOutline(px, py, BUTTON_W, BUTTON_H, 0xFF000000);
        graphics.drawString(font, text, px + (BUTTON_W - font.width(text)) / 2, py + 3,
            0xE8E8E8, false);
    }
}
