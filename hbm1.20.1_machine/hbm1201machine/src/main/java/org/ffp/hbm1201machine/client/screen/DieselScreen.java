package org.ffp.hbm1201machine.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import com.fireflytech.core.client.screen.BaseScreen;
import com.fireflytech.core.common.util.UnitFormat;
import org.ffp.hbm1201machine.common.machine.behavior.DieselBehavior;
import org.ffp.hbm1201machine.common.menu.DieselMenu;
import org.jetbrains.annotations.Nullable;

/** Diesel generator, old {@code generators/gui_diesel.png} 176x203. */
public class DieselScreen extends BaseScreen<DieselMenu> {

    private static final int TANK_X = 35;
    private static final int TANK_Y = 17;
    private static final int TANK_W = 16;
    private static final int TANK_H = 52;

    private static final int ENERGY_X = 141;
    private static final int ENERGY_Y = 17;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    private static final int TOGGLE_X = 89;
    private static final int TOGGLE_Y = 61;
    private static final int TOGGLE_W = 16;
    private static final int TOGGLE_H = 14;

    public DieselScreen(DieselMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 203;
        this.background = MachineGuiTextures.DIESEL;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)
            && minecraft != null && minecraft.gameMode != null) {
            playButtonClick();
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DieselMenu.BUTTON_TOGGLE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderPanel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawFluidGauge(graphics, leftPos + TANK_X, topPos + TANK_Y, TANK_W, TANK_H,
            menu.tankFluid(), menu.tankAmount(), DieselBehavior.TANK_CAPACITY);
        drawSheetGauge(graphics, background, leftPos + ENERGY_X, topPos + ENERGY_Y,
            ENERGY_W, ENERGY_H, 176, 0, 16, 52, menu.energy(), DieselBehavior.MAX_POWER);
        int color = menu.isRunning() ? 0xFF1F7F1F : menu.isOn() ? 0xFF7F5F1F : 0xFF3F3F3F;
        graphics.fill(leftPos + TOGGLE_X, topPos + TOGGLE_Y,
            leftPos + TOGGLE_X + TOGGLE_W, topPos + TOGGLE_Y + TOGGLE_H, color);
        graphics.drawString(font, menu.isOn() ? "ON" : "OFF",
            leftPos + TOGGLE_X + 1, topPos + TOGGLE_Y + 3, 0xFFFFFF, false);
    }

    @Override
    protected void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY, tankLine(menu.tankFluid(), menu.tankAmount()),
                Component.translatable("gui.hbm1201machine.fuel_heat", menu.heatPerMb()));
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.literal(UnitFormat.fe(menu.energy()) + " / "
                    + UnitFormat.fe(DieselBehavior.MAX_POWER) + " FE"));
        }
        if (isHovering(TOGGLE_X, TOGGLE_Y, TOGGLE_W, TOGGLE_H, mouseX, mouseY)) {
            tooltip(graphics, mouseX, mouseY,
                Component.translatable(menu.isOn() ? "gui.hbm1201machine.engine.on" : "gui.hbm1201machine.engine.off"),
                Component.translatable("gui.hbm1201machine.diesel.toggle_hint"));
        }
    }

    private Component tankLine(@Nullable Fluid fluid, int amount) {
        String name = fluid == null ? "Empty"
            : new net.minecraftforge.fluids.FluidStack(fluid, 1).getDisplayName().getString();
        return Component.literal(name + " " + amount + " / "
            + DieselBehavior.TANK_CAPACITY + " mB");
    }
}
