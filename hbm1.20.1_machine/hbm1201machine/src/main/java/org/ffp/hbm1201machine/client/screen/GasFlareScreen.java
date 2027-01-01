package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.GasFlareBehavior;
import org.ffp.hbm1201machine.common.menu.GasFlareMenu;
import org.jetbrains.annotations.Nullable;

/** Gas flare, old {@code gui_flare_stack.png} (176x203), valve/ignition buttons. */
public class GasFlareScreen extends BaseScreen<GasFlareMenu> {

    private static final int TANK_X = 35;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int POWER_X = 143;
    private static final int POWER_BOTTOM = 69;
    private static final int POWER_H = 52;

    private static final int VALVE_X = 79;
    private static final int VALVE_Y = 15;
    private static final int VALVE_W = 35;
    private static final int VALVE_H = 10;

    private static final int IGNITION_X = 79;
    private static final int IGNITION_Y = 49;
    private static final int IGNITION_W = 35;
    private static final int IGNITION_H = 14;

    private static final int FLAME_X = 88;
    private static final int FLAME_Y = 29;

    public GasFlareScreen(GasFlareMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.background = MachineGuiTextures.FLARE_STACK;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Old GUI hides the title; only the inventory label is drawn.
        graphics.drawString(font, Component.translatable("container.inventory"), 8,
            imageHeight - 94, 0x404040, false);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int fill = (int) Math.min(POWER_H,
            menu.power() * POWER_H / Math.max(1L, GasFlareBehavior.MAX_POWER));
        if (fill > 0) {
            blit(graphics, background, leftPos + POWER_X, topPos + POWER_BOTTOM - fill,
                176, 94 - fill, 16, fill);
        }
        if (menu.isOn()) {
            blit(graphics, background, leftPos + VALVE_X, topPos + VALVE_Y, 176, 0,
                VALVE_W, VALVE_H);
        }
        if (menu.doesBurn()) {
            blit(graphics, background, leftPos + IGNITION_X, topPos + IGNITION_Y, 176, 10,
                IGNITION_W, IGNITION_H);
        }
        if (menu.isOn() && menu.doesBurn() && menu.amount() > 0) {
            blit(graphics, background, leftPos + FLAME_X, topPos + FLAME_Y, 176, 24, 18, 18);
        }
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.fluid(), menu.amount(), menu.capacity());
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.fluid(), menu.amount(),
                menu.capacity()));
        }
        if (isHovering(POWER_X, TANK_Y, 16, POWER_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.literal(
                menu.power() + " / " + GasFlareBehavior.MAX_POWER + " FE"));
        }
        if (isHovering(VALVE_X, VALVE_Y, VALVE_W, VALVE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, Component.translatable(menu.isOn() ? "gui.hbm1201machine.gas_flare.valve_open" : "gui.hbm1201machine.gas_flare.valve_closed"),
                Component.translatable("gui.hbm1201machine.click_toggle"));
        }
        if (isHovering(IGNITION_X, IGNITION_Y, IGNITION_W, IGNITION_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.doesBurn() ? "gui.hbm1201machine.gas_flare.ignition_burning"
                    : "gui.hbm1201machine.gas_flare.ignition_vent"),
                Component.translatable("gui.hbm1201machine.click_toggle"));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(89, 16, 16, 10, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                GasFlareMenu.BUTTON_VALVE);
            return true;
        }
        if (button == 0 && isHovering(89, 50, 16, 14, mouseX, mouseY)) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                GasFlareMenu.BUTTON_IGNITION);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static Component tankLine(@Nullable Fluid fluid, int amount, int capacity) {
        if (fluid == null) return Component.translatable("gui.hbm1201machine.empty");
        return Component.literal(new net.minecraftforge.fluids.FluidStack(fluid, 1)
            .getDisplayName().getString() + " " + UnitFormat.mb(amount) + " / "
            + UnitFormat.mb(capacity));
    }
}
